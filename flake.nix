{
  description = "KDE Connect APK Install + WiFi Share plugin (Android + Desktop)";

  inputs = {
    nixpkgs.url = "github:NixOS/nixpkgs/nixos-unstable";
  };

  outputs = { self, nixpkgs }:
  let
    system = "x86_64-linux";
    pkgs = import nixpkgs {
      inherit system;
      config = {
        allowUnfree = true;
        android_sdk.accept_license = true;
      };
    };

    androidComposition = pkgs.androidenv.composeAndroidPackages {
      buildToolsVersions = [ "34.0.0" "35.0.0" ];
      platformVersions = [ "34" "35" ];
      includeEmulator = true;
      emulatorVersion = "35.3.12";
      includeSystemImages = true;
      systemImageTypes = [ "google_apis" ];
      abiVersions = [ "x86_64" ];
      includeNDK = false;
      includeSources = false;
    };

    androidsdk = androidComposition.androidsdk;
  in
  {
    devShells.${system} = {
      default = pkgs.mkShell {
        buildInputs = with pkgs; [
          androidsdk
          jdk17
          gradle
          shellcheck
          android-tools
          qrencode
          dbus
        ];

        ANDROID_HOME = "${androidsdk}/libexec/android-sdk";
        ANDROID_SDK_ROOT = "${androidsdk}/libexec/android-sdk";
        JAVA_HOME = pkgs.jdk17.home;

        shellHook = ''
          echo "KDE Connect APK Install plugin dev environment"
          echo ""
          echo "  ./android/gradlew test           # JVM unit tests"
          echo "  ./android/gradlew assembleDebug   # build debug APK"
          echo "  ./ci/run-emulator-tests.sh        # full test suite (needs KVM)"
          echo "  shellcheck desktop/kdeconnect-apkinstall-cli"
          echo ""
        '';
      };

      android = pkgs.mkShell {
        buildInputs = with pkgs; [
          androidsdk
          jdk17
          gradle
        ];

        ANDROID_HOME = "${androidsdk}/libexec/android-sdk";
        ANDROID_SDK_ROOT = "${androidsdk}/libexec/android-sdk";
        JAVA_HOME = pkgs.jdk17.home;
      };

      emulator = pkgs.mkShell {
        buildInputs = with pkgs; [
          androidsdk
          jdk17
          gradle
          android-tools
        ];

        ANDROID_HOME = "${androidsdk}/libexec/android-sdk";
        ANDROID_SDK_ROOT = "${androidsdk}/libexec/android-sdk";
        JAVA_HOME = pkgs.jdk17.home;

        shellHook = ''
          echo "Emulator dev shell. To create and boot an AVD:"
          echo ""
          echo "  avdmanager create avd -n test -k 'system-images;android-34;google_apis;x86_64'"
          echo "  emulator -avd test -no-window -gpu swiftshader_indirect"
          echo ""
        '';
      };
    };
  };
}
