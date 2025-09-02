# Lazy Mixology RuneLite Plugin

## Project Overview
A RuneLite plugin for Old School RuneScape's Mastering Mixology minigame that provides intelligent backlog
tracking and processing guidance.

## Key Features
- **Real-time Processing Tracking**: Monitors station varbits to detect when potions are processed at Alembic
(Crystalised), Agitator (Homogenised), and Retort (Concentrated)
- **Smart Backlog Management**: Tracks all 21 required potions (7 base types × 3 modifiers) with completion
status
- **Order Fulfillment Detection**: Parses chat messages to remove delivered potions from tracking
- **Processing Priority Logic**: Crystalised → Concentrated → Homogenised processing order
- **Current Order Integration**: Prioritizes potions matching active orders when removing delivered items

## Architecturedaf

### Core Classes
- **LazyMixologyPlugin.java**: Main plugin class with event handling and game state monitoring
- **ProcessedPotion.java**: Data model tracking potions with their specific applied modifiers
- **BacklogPotion.java**: Represents required potions with completion status
- **PotionType.java**: Enum of 7 base potion types with display names and item IDs
- **PotionModifier.java**: Enum of 3 processing modifiers

### Key Varbits
- `VARBIT_ALEMBIC_POTION` (11342): Tracks Alembic processing state
- `VARBIT_AGITATOR_POTION` (11340): Tracks Agitator processing state
- `VARBIT_RETORT_POTION` (11341): Tracks Retort processing state

### Critical Implementation Details
- **Completion Logic**: Processed potions are considered complete (not base + processed)
- **Chat Message Parsing**: Detects "deposit some" + "fulfil an order" messages for delivery tracking
- **Station Processing**: Uses varbit changes from 0→non-zero to detect processing completion
- **Priority Removal**: When fulfilling orders, prioritizes current orders first, then processing priority
order

## Testing Commands
Since this is a RuneLite plugin, testing requires running within the OSRS game environment.

The user will have to manually build and verify for you.

## Common Issues & Solutions
1. **Processed potions not marked complete**: Ensure completion logic only checks `hasProcessed`, not `hasBase
&& hasProcessed`
2. **Station detection not working**: Verify varbit constants match game values (11342, 11340, 11341)
3. **Order fulfillment not tracking**: Check chat message format matches "deposit some [potion] and fulfil an
order"
4. **Priority logic incorrect**: Processing order should be Crystalised → Concentrated → Homogenised

## Development Notes
- All processed potions of same base type share identical item IDs, requiring varbit-based tracking
- Game prioritizes potions matching current orders when possible for fulfillment
- Plugin handles partial order fulfillment by removing one potion at a time
- Station varbits reset to 0 when processing completes, enabling detection of processing events