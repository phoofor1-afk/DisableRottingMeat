# Disable Rotting Meat (NeoForge 1.21.1)

Companion-mod source project for TheBigThree.

## What it does
- Cancels normal entity/player block-placement events for `thebigthree:corpse_block`.
- Scans each chunk when it loads on the server and replaces existing `thebigthree:corpse_block` blocks with air.
- Does not modify TheBigThree's jar or other blocks/entities.

## Build
Requires Java 21 and Gradle 8.8+.
Run `gradle build` in this folder. The jar will be in `build/libs/`.

## Important limitation
This source has not been compiled or tested in a running Minecraft instance here.
NeoForge placement events do not intercept every direct `Level#setBlock` call made internally by another mod. If TheBigThree creates this block through a direct Java call after a chunk has already loaded, a Mixin/core hook is needed to guarantee prevention at the source. This project handles ordinary placement and removes existing blocks when their chunks load; do not treat it as a verified total shutdown until tested against the exact TheBigThree build.
