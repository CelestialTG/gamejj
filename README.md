# Pickaxe Autoswap

Client-side Fabric mod for Minecraft **1.21.11**.

## Features

Press **F4** to toggle the automation on or off. It starts disabled. While enabled, the mod:

- holds sneak and continuously attacks, letting vanilla Minecraft handle block breaking;
- automatically equips a replacement pickaxe when the held pickaxe breaks, searching the hotbar first and then the main inventory;
- eats food when the hunger bar is below half (fewer than 10 of 20 hunger points), if food is available in the inventory.

The feature pauses while a screen is open or the game is paused. If there is no food, the mod does not eat. The F4 key can be changed in **Options → Controls → Key Binds**.

## Build

Requires **JDK 21**. From the project directory run:

```sh
./gradlew build
```

The remapped mod jar will be in `build/libs/`.
