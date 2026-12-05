# Minecraft NeoForge animation and VFX skills

Agent Skills for building vanilla-like player and entity animation and visual effects for Minecraft NeoForge 1.21.1. The repository also includes the research notes, visual references, Atlas VFX, and a portable copy of the example laboratory.

## Install in an AI coding agent

Both skills use the open Agent Skills format (`SKILL.md`) and are kept under `skills/` so each can be installed independently.

With the Skills CLI, install either skill from GitHub:

```sh
npx skills add toinsql/minecraft-neoforge-animation-vfx --skill minecraft-neoforge-animation
npx skills add toinsql/minecraft-neoforge-animation-vfx --skill minecraft-neoforge-vfx
```

To keep the Atlas, visual gallery, and runnable examples available to the agent, clone this repository and open its root folder:

```sh
git clone https://github.com/toinsql/minecraft-neoforge-animation-vfx.git
```

You can also copy either folder under `skills/` into the skills directory supported by your agent. The two main skills link to shared references in this repository, so cloning the full repository preserves those links.

## What's included

| Resource | Location |
|---|---|
| Player, entity, item, and block animation | [minecraft-neoforge-animation](skills/minecraft-neoforge-animation/SKILL.md) |
| Combat, HUD, environment, mobs, light, and VFX art | [minecraft-neoforge-vfx](skills/minecraft-neoforge-vfx/SKILL.md) |
| Vanilla-like prompts and VFX review guidance | [VFX prompt references](skills/minecraft-neoforge-vfx/references/prompts.md) |
| Runnable NeoForge examples and editable art | [Laboratory](lab-portable/README.md) |
| Source research and method notes | [Audit](audit/README.md) |
| Visual studies and screenshots | [Visual gallery](referencias-visuais/INDEX.md) |
| Prompt composer and term catalog | [Atlas VFX](atlas-vfx/index.html) |

Invoke `$minecraft-neoforge-animation` or `$minecraft-neoforge-vfx` in an agent that supports Agent Skills. Examples:

- `$minecraft-neoforge-animation Create a readable player pose for preparing and releasing a crystal on tick 8. Show first person and third person.`
- `$minecraft-neoforge-vfx Design an ice ability with windup, flight, impact, and an extra effect near water. Provide a vanilla-style prompt and an animated sprite prompt with UVs and frame order.`

## License

The project content is licensed under the MIT License.
