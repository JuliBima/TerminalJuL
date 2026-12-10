#!/data/data/com.termux/files/usr/bin/bash
set -e
pkg update && pkg upgrade -y
pkg install proot-distro git curl wget -y
proot-distro install ubuntu
echo "Ubuntu installed. Next: proot-distro login ubuntu"
