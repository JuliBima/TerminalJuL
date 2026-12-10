#!/bin/bash
set -e
apt update && apt upgrade -y
apt install curl git ca-certificates -y
uname -m
ldd --version
echo "Check Kiro CLI's current Linux ARM64 support before installing."
