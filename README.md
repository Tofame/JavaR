# JavaR 2.0 — ECS 2D RPG Engine

JavaR is a data-oriented **Entity Component System (ECS)** 2D RPG engine written in Java 21 with a **Tibia-inspired 4-channel masked paperdoll rendering system**.
*(Code is open source; assets under `src/main/resources` remain non-open-source.)*

## Architecture Highlights
- **Sparse-Set ECS (`com.javar.ecs`)**: Generational `EntityId` packing, O(1) `ComponentStore<T>` with swap-with-last dense packing, typed `EventBus`, and ordered `UpdatePhase` system pipeline.
- **Tibia-Style Paperdoll & Mask Engine (`com.javar.appearance`)**:
  - Classic **133-color Tibia palette** (7 brightness/saturation rows × 19 columns).
  - Supports both **explicit 4-channel RGBA masks** (Yellow = Head/Hair, Red = Primary, Green = Secondary, Blue = Detail) and **luminance-preserving smart recoloring** (preserves pixel-art outlines, eye highlights, and dual-tone accents).
  - Per-direction depth ordering (`LEFT_HAND`, `RIGHT_HAND`, `BACK_CAPE`) with an LRU-cached `PaperdollCompositor` so zero pixel blending runs per frame.
- **Clean Engine & Rendering (`com.javar.engine`, `com.javar.render`)**:
  - Single-threaded fixed-timestep (`60 Hz`) simulation loop + triple-buffered `BufferStrategy` rendering.
  - Culled tilemap rendering, Y-sorted entities, hit flashes, layered magic effects, floating damage/heal/XP popups, RPG HUD, Character Creator with live rotate/walk preview, Class Selection (`Warrior`, `Rogue`, `Sorcerer`), and live-dyeable Inventory/Equipment screen.
  - Classpath-safe `AssetManager` and `AudioManager` supporting all bundled `.wav` music & SFX tracks.

## Build & Run
Requires **JDK 21+** and **Maven 3.9+**.

```bash
# Run unit tests
mvn test

# Run directly via Maven
mvn exec:java

# Build runnable fat JAR
mvn clean package
java -jar target/JavaR-2.0.0-SNAPSHOT.jar
```

## Controls
| Context | Controls |
| --- | --- |
| **Movement** | `W A S D` or Arrow Keys |
| **Attack / Class Skill** | `Space` or `R` (Attack), `Q` (Class Skill) |
| **Interact / Loot / Talk** | `E` or `Enter` |
| **Quick Consumables** | `H` (Health Potion), `F` (Mana Crystal) |
| **Equipment & Inventory** | `I` (Toggle), `Enter` (Equip/Use), `C` (Dye Equipped Item) |
| **Character Creator** | `W/S` Row, `A/D` Step ±1, `Shift+A/D` Step Row, `Q/E` Rotate, `Space` Walk, `R` Randomize, `X` Reset Color |
| **System** | `P` / `Esc` Pause, `M` Mute Audio, `T` / `F3` Debug Telemetry (`C` toggles Colliders) |

## Credits
- Inspired by RyiSnow's 2D RPG tutorial series and classic Tibia outfit masking.
- Icon pack credits: Cheshire (`lovelytoaster` on itch.io).
