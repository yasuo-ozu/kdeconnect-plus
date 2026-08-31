/*
 * SPDX-FileCopyrightText: 2026 yasuo-ozu
 *
 * SPDX-License-Identifier: GPL-2.0-only OR GPL-3.0-only OR LicenseRef-KDE-Accepted-GPL
 */

#include "apkinstallplugin.h"

#include <KLocalizedString>
#include <KPluginFactory>

#include <QDBusConnection>
#include <QFile>
#include <QFileInfo>
#include <QUrl>

#include <core/daemon.h>
#include <core/networkpacket.h>

K_PLUGIN_CLASS_WITH_JSON(ApkInstallPlugin, "kdeconnect_apkinstall.json")

ApkInstallPlugin::ApkInstallPlugin(QObject *parent, const QVariantList &args)
    : KdeConnectPlugin(parent, args)
{
}

void ApkInstallPlugin::connected()
{
}

QString ApkInstallPlugin::dbusPath() const
{
    return QLatin1String("/modules/kdeconnect/devices/%1/apkinstall").arg(device()->id());
}

void ApkInstallPlugin::receivePacket(const NetworkPacket &np)
{
    if (np.type() != PACKET_TYPE_APK_INSTALL_RESPONSE) {
        return;
    }

    if (np.has(QStringLiteral("error"))) {
        const QString error = np.get<QString>(QStringLiteral("error"));
        Q_EMIT apkInstallError(error);
        return;
    }

    if (np.has(QStringLiteral("status"))) {
        const QString status = np.get<QString>(QStringLiteral("status"));
        const QString filename = np.get<QString>(QStringLiteral("filename"));
        Q_EMIT apkInstallStatus(status, filename);
        return;
    }

    if (np.has(QStringLiteral("installed"))) {
        const QString packageName = np.get<QString>(QStringLiteral("packageName"));
        const bool installed = np.get<bool>(QStringLiteral("installed"));
        Q_EMIT packageQueryResult(packageName, installed);
        return;
    }

    if (np.get<QString>(QStringLiteral("action")) == QStringLiteral("list")) {
        const QString packagesStr = np.get<QString>(QStringLiteral("packages"));
        const QStringList packages = packagesStr.split(QLatin1Char(','), Qt::SkipEmptyParts);
        Q_EMIT packageListResult(packages);
        return;
    }
}

void ApkInstallPlugin::sendApk(const QString &filePath)
{
    QFileInfo fi(filePath);
    if (!fi.exists() || !fi.isReadable()) {
        Q_EMIT apkInstallError(QStringLiteral("File not found or not readable: %1").arg(filePath));
        return;
    }

    if (!fi.suffix().toLower().endsWith(QLatin1String("apk"))) {
        Q_EMIT apkInstallError(QStringLiteral("File is not an APK: %1").arg(filePath));
        return;
    }

    sendApkPayload(filePath);
}

void ApkInstallPlugin::sendApkPayload(const QString &filePath)
{
    QFileInfo fi(filePath);
    QSharedPointer<QFile> file(new QFile(filePath));

    if (!file->open(QIODevice::ReadOnly)) {
        Q_EMIT apkInstallError(QStringLiteral("Cannot open file: %1").arg(filePath));
        return;
    }

    NetworkPacket np(PACKET_TYPE_APK_INSTALL);
    np.set(QStringLiteral("filename"), fi.fileName());
    np.setPayload(file, fi.size());
    sendPacket(np);
}

void ApkInstallPlugin::queryPackage(const QString &packageName)
{
    NetworkPacket np(PACKET_TYPE_APK_INSTALL_REQUEST);
    np.set(QStringLiteral("action"), QStringLiteral("query"));
    np.set(QStringLiteral("packageName"), packageName);
    sendPacket(np);
}

void ApkInstallPlugin::listPackages()
{
    NetworkPacket np(PACKET_TYPE_APK_INSTALL_REQUEST);
    np.set(QStringLiteral("action"), QStringLiteral("list"));
    sendPacket(np);
}

#include "apkinstallplugin.moc"
