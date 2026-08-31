kdeconnect_add_plugin(kdeconnect_apkinstall SOURCES apkinstallplugin.cpp)
target_link_libraries(kdeconnect_apkinstall
    kdeconnectcore
    Qt::DBus
    KF6::I18n)
