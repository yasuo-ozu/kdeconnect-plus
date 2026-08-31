{ pkgs, lib, ... }:

let
  cli = pkgs.writeShellApplication {
    name = "kdeconnect-apkinstall";
    runtimeInputs = with pkgs; [
      dbus
      android-tools
      coreutils
      gnugrep
      gawk
    ];
    text = builtins.readFile ./desktop/kdeconnect-apkinstall-cli;
  };

  desktop-plugin-src = pkgs.runCommand "kdeconnect-apkinstall-desktop-src" {} ''
    mkdir -p $out
    cp ${./desktop/apkinstallplugin.h} $out/apkinstallplugin.h
    cp ${./desktop/apkinstallplugin.cpp} $out/apkinstallplugin.cpp
    cp ${./desktop/kdeconnect_apkinstall.json} $out/kdeconnect_apkinstall.json
    cp ${./desktop/CMakeLists.txt} $out/CMakeLists.txt
  '';
in
{
  inherit cli desktop-plugin-src;
}
