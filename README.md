# Example
Implements helpers for a variant of the "premake backup potions" strategy shown [in this video](https://www.youtube.com/watch?v=5RZjx0MgHQQ).


Our goal here is to always have one homogenized, one agitated, and one concentrated version
of each non-single-element potion in our "backup" storage.
When we get an order, we restock any missing backup potions and
make our current order's potions, then deposit **twice**. When deciding
which potions in the current order are actually worth making, we 
use the "Optimized point distribution" outlined in the Mastering Mixology Strategy
plugin: https://runelite.net/plugin-hub/show/mastering-mixology-strategy


## How the plugin works
We keep track of the current order and current backlog to determine
which potions you need to make, then tell you the order in which to make them.
The order is important here: following it will allow you to process
the potions without needing to manually use them on each station.

The main advantage of pre-making potions is that it lets you "double deposit"
and save time running compared to individually making each order.
If you want to, you can deposit more than twice and the plugin will
tell you what you need to do to get back 