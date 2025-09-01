# Lazy Mixology

## The high-level idea:
Keep a "backlog" of pre-made potions, make the current order 
(minus any triple-same-element potions), then deposit multiple times at once. This
saves time running between stations. The plugin will tell you the proper order
in which to make the potions to minimize running between stations. Since the stations
process potions in the order in which they appear in your inventory, this means that you'll
first be making *all* the potions to crystalize, then *all* the potions to homogenize,
then *all* the potions to concentrate.


## About the Mastering Mixology Minigame
Full wiki page here: https://oldschool.runescape.wiki/w/Mastering_Mixology

Entering the main area of the minigame will cause the HUD to appear on the top left of the player's game client. This shows the potion bases that must be made, how they should be processed, and how much reagent (paste) remains in the hopper. Each usage of a reagent requires 10 paste. For example, a mystic mana amalgam requires two inputs of mox and one of aga, for a total of 20 mox paste and 10 aga paste.

Players can pull the respective levers in any order. The pastes are not consumed until the potion base is taken from the mixing vessel behind them. If all three spots in the mixer are full, pulling any of the levers will also override the oldest element selected. This allows for correcting mistakes without wasting any paste. For example, if the currently selected mixture is mox-lye-mox, then pulling the aga lever once will remove the first mox paste and result in a lye-mox-aga mix. If the hopper does not contain sufficient paste to create the potion indicated by the inputs, the player will be prevented from taking the potion from the mixer. Lacking the appropriate Herblore level for a potion will also prevent the player from taking it out of the mixer. The player can boost to get orders requiring higher-level potions, the level requirements stop you from receiving orders of that type, and pulling the potion out of the Mixing vessel.

Lastly, the names of each base act as a mnemonic and give a hint to their ingredient combination. For example, Marley's MoonLight is made from mox-mox-lye and AquaLux Amalgam is made from aga-lye-aga.

After making the unfinished potion base, players must either concentrate, homogenise, or crystalise it at the corresponding workstation (the retort, agitator, and alembic respectively) to complete the potion. Potions do not follow a recipe beyond prior mixing; a potion may need to be homogenized once, but the same potion on a later order may require crystallization instead. Once the potion is made, complete the order by placing it on the conveyor belt. Players with a higher Herblore level will process unfinished potion bases faster. If the machine is left-clicked, the first unprocessed potion in the player's inventory will be input to the machine, regardless if it fulfills a current order. If the player has multiple unprocessed potions in their inventory, a specific potion can be used on the machine, to avoid incorrectly processing a different potion.


## Implementation details

At any given time, the plugin should keep track of the player's current inventory
and the current active order. It should instruct the user to first make potions to fill up the user's "backlog"
with the following potions:
- MMA: Crystalised
- MML: Crystalised
- AAM: Crystalised
- ALA: Crystalised
- MLL: Crystalised
- ALL: Crystalised
- MAL: Crystalised
- MMA: Concentrated
- MML: Concentrated
- AAM: Concentrated
- ALA: Concentrated
- MLL: Concentrated
- ALL: Concentrated
- MAL: Concentrated
- MMA: Homogenised
- MML: Homogenised
- AAM: Homogenised
- ALA: Homogenised
- MLL: Homogenised
- ALL: Homogenised
- MAL: Homogenised

The list of potions should appear in its own UI element; if a potion is both created and processed,
it should not appear in the list. If it is created, but not processed, it should appear yellow.
If it is not created or processed it should appear red in the list.

In addition, it should include the user's **current order** in the list of potions to make.

**When instructing the user to make potions, the order of potions to make should be based on 
the processing strategy: all crystalized potions should come first, then all concentrated,
then all homogenised.**

Once the user has created all of the necessary potions to meet the current order + the backlog,
highlight the relevant station for the next processing step, until all of the processing for
the relevant station is completed. Homogenisation = Agitator; Crystalisation = Alembic; Concentration = Retort.

Keep in mind that **the first unprocessed potion in the player's
inventory will be the one that's used at the station.** So if, for example, the first unprocesed
potion in the player's inventory is an MLL, and the player already has a Crystalized and Concentrated MLL,
you should highlight the Homogenising station, since they still need a Homogenised MLL.