/*
 * SPDX-FileCopyrightText: 2026 yasuo-ozu
 *
 * SPDX-License-Identifier: GPL-2.0-only OR GPL-3.0-only OR LicenseRef-KDE-Accepted-GPL
 */

#pragma once

#include <QProcess>
#include <core/kdeconnectplugin.h>

#define PACKET_TYPE_APK_INSTALL QStringLiteral("kdeconnect.apkinstall")
#define PACKET_TYPE_APK_INSTALL_REQUEST QStringLiteral("kdeconnect.apkinstall.request")
#define PACKET_TYPE_APK_INSTALL_RESPONSE QStringLiteral("kdeconnect.apkinstall.response")

class ApkInstallPlugin : public KdeConnectPlugin
{
    Q_OBJECT
    Q_CLASSINFO("D-Bus Interface", "org.kde.kdeconnect.device.apkinstall")

public:
    explicit ApkInstallPlugin(QObject *parent, const QVariantList &args);

    void receivePacket(const NetworkPacket &np) override;
    void connected() override;
    QString dbusPath() const override;

    Q_SCRIPTABLE void sendApk(const QString &filePath);
    Q_SCRIPTABLE void queryPackage(const QString &packageName);
    Q_SCRIPTABLE void listPackages();

Q_SIGNALS:
    Q_SCRIPTABLE void apkInstallStatus(const QString &status, const QString &filename);
    Q_SCRIPTABLE void apkInstallError(const QString &error);
    Q_SCRIPTABLE void packageQueryResult(const QString &packageName, bool installed);
    Q_SCRIPTABLE void packageListResult(const QStringList &packages);

private:
    void sendApkPayload(const QString &filePath);
};
