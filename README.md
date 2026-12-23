# CoralWinter
A simple CoralMC snowball fight lobby plugin replica. 
Credits to Ytnoos and [CoralMC](https://www.coralmc.it/) for the idea and for inspiring me (This is an external plugin, I am not part of the CoralMC team or affiliated in any way)
Made this for fun, coding is one of my hobby and I don't do it for commercial purposes.
Works on Spigot and Paper from 1.8.8 to 1.21.11 with a single jar. No dependencies required.

Links: [SpigotMC](https://www.spigotmc.org/resources/coralwinter.121306/), [Polymart](https://polymart.org/resource/coralwinter.5194), [Contact me](https://t.me/itz_Crih)
## What will this do?
Assuming that you already have a snowy lobby, this plugin will let player break just the snow (it will get replaced some seconds later), which will give the player a snowball. Throwing the snowball at a player will hit them and apply knock back only if both players have the shovel or snowballs in their hands.
## Extra features
- Snowfall (basically snow particles).
- Thrown snowballs leave a trail and pile up snow in a circle where they land, which goes back to normal after 5 seconds. The shovel's right-click ability does the same where its arrow explodes.
- Advent calendar GUI (December 1-25) with configurable rewards.
- Snowball fight stats and leaderboard.
- Christmas countdown title on join.
- Shovel item, title and lore customizable in configuration.
- Break the snow blocks with a diamond shovel and get a snowball.
- Broken snow blocks will respawn after a few seconds. 
- PvP only enabled if you have a snowball in your hand.
- Santashovel command will give you a custom shovel with custom display name and lore.
- Break & place blocks protection included! (you can disable it on the config).
## Terms of services
You will only have to comply with these terms if you use the code or fork the repo.
If you simply use the compiled version (i.e. the release on GitHub/SpigotMC/Polymart) you don't have to worry!
- You can only use this for private and personal use, not commercial use.
- You cannot claim that this code was created by you.
- You cannot remove the comments and the credits from the code.
- If you use it, you must credit me (itzCrih), and you must link this repository.
## FAQ
1. Why I don't see snow falling in the world? Make sure particles are enabled and you have optifine animations all enabled
2. How come I can break all the blocks with any tool? This plugin was invented to be placed in a lobby, so you need to make sure you have a core that limits block breaking or enable block protection from the configuration.
## Commands & Permissions
- /coralwinter - `coralwinter.command.help` - Main command;
- /coralwinter santashovel - `coralwinter.command.santashovel` - Get your own shovel;
- /coralwinter reload - `coralwinter.command.reload` - Reloads configurations;
- /coralwinter snow <player> - `coralwinter.command.snow` - Generates snow particles near the selected player.
- /coralwinter addsnow - `coralwinter.command.addsnow` - Generates snow blocks in the lobby
- /coralwinter advent - `coralwinter.command.advent` - Opens the advent calendar (everyone by default);
- /coralwinter stats - `coralwinter.command.top` - Your snowball stats;
- /coralwinter top - `coralwinter.command.top` - Snowball leaderboard;
- /coralwinter version - `coralwinter.command.version` - Debug information (Dev-only)
## Install
To install the plugin follow the steps below.
1. Download `CoralWinter.jar` from [repository's release](https://github.com/itzCrih/CoralWinter/releases);
2. Put `CoralWinter.jar` into your plugins' folder and change the configuration to your liking.
3. Start your server and have fun!
## TODO (Next updates?)
- Snowball fight events

Suggest me something to add to this plugin! [Contact me](https://t.me/itz_Crih)
***
