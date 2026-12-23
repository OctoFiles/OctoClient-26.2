# OctoClient Steuerungsdienst (ohne Minecraft)

`octoclient-control.py` stellt die Handy-API, die Web-Oberfläche, die UDP-Erkennung,
den Tunnel und die Veröffentlichung über die öffentliche Cosmetics-API bereit –
auch wenn Minecraft nicht läuft. Die Loadout-Datei wird in die Profil-Configs
geschrieben; die Mod liest sie beim Start und bei Änderungen.

Start als systemd-User-Dienst:

```bash
mkdir -p ~/.config/systemd/user
cp standalone/octoclient-control.service ~/.config/systemd/user/
systemctl --user daemon-reload
systemctl --user enable --now octoclient-control.service
```

Der Dienst nutzt `npx localtunnel` für den Tunnel (Fallback: `cloudflared`),
Port 8765 (HTTP) und 8766 (UDP). Zugriffsschlüssel: `config/octoclient_mobile_key.txt`.
