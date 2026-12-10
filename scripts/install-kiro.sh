#!/bin/bash
set -e
# Run only inside a supported Ubuntu/Linux environment.
curl -fsSL https://cli.kiro.dev/install | bash
kiro-cli --version
