{
  description = "Toolchain for building Logseq OG (Electron desktop app + Capacitor Android app)";

  inputs = {
    nixpkgs.url = "github:NixOS/nixpkgs/nixos-26.05";
  };

  outputs = { self, nixpkgs }:
    let
      system = "x86_64-linux";

      pkgs = import nixpkgs {
        inherit system;
        config = {
          # The Android SDK is unfree and requires accepting its license.
          allowUnfree = true;
          android_sdk.accept_license = true;
        };
      };

      # Versions match .github/workflows (NODE_VERSION 22, JAVA_VERSION 17).
      # JDK 17 is required: the Android Gradle wrapper (Gradle 8.0.2) does not
      # run on newer JDKs.
      jdk = pkgs.jdk17;
      nodejs = pkgs.nodejs_22;
      yarn = pkgs.yarn.override { inherit nodejs; };
      clojure = pkgs.clojure.override { inherit jdk; };

      # android/variables.gradle: compileSdk 33; some Capacitor plugins use 34,
      # and the send-intent plugin pins 31.
      # build-tools 33.0.1 is the AGP 8.1 default; 34.0.0 is what CI signs with.
      androidComposition = pkgs.androidenv.composeAndroidPackages {
        platformVersions = [ "31" "33" "34" ];
        buildToolsVersions = [ "33.0.1" "34.0.0" ];
        includeEmulator = false;
        includeSystemImages = false;
        includeNDK = false;
      };
      androidSdk = androidComposition.androidsdk;
      androidSdkRoot = "${androidSdk}/libexec/android-sdk";
    in
    {
      packages.${system} = {
        inherit androidSdk;
      };

      devShells.${system}.default = pkgs.mkShell {
        packages = [
          jdk
          nodejs
          yarn
          clojure
          androidSdk
          pkgs.git
          pkgs.python3 # node-gyp
          pkgs.pkg-config
          pkgs.gnumake
          # canvas (node-canvas) build dependencies, as installed in CI
          pkgs.cairo
          pkgs.pango
          pkgs.libjpeg
          pkgs.giflib
          pkgs.librsvg
          pkgs.pixman
        ];

        JAVA_HOME = jdk.home;
        ANDROID_HOME = androidSdkRoot;
        ANDROID_SDK_ROOT = androidSdkRoot;
        # Use the SDK's aapt2 rather than the one Gradle downloads from Maven.
        # Native Electron addons (better-sqlite3, electron-deeplink) are shipped
        # in the AppImage; keep the Nix linker wrapper from baking /nix/store
        # RUNPATHs into them so they resolve against the target system's libs.
        NIX_DONT_SET_RPATH = "1";
        NIX_NO_SELF_RPATH = "1";
        GRADLE_OPTS ="-Dorg.gradle.project.android.aapt2FromMavenOverride=${androidSdkRoot}/build-tools/34.0.0/aapt2";

        shellHook = ''
          echo "Logseq OG toolchain: node $(node --version), java ${jdk.version}, clojure ${clojure.version}"
        '';
      };

      formatter.${system} = pkgs.nixpkgs-fmt;
    };
}
