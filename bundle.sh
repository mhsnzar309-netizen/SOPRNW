set -eu
curl -fsSL https://github.com/XTLS/Xray-core/releases/download/v26.11.9/Xray-windows-64.zip -o core.zip
echo "1262522266337b824f07beb8e1375786b437683b3890105469088f8e17e0a69d  core.zip" | sha256sum -c -
(cd Frostline && jar xf ../core.zip xray.exe LICENSE)
