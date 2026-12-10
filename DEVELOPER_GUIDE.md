# Cattributes Developer Guide (Minecraft 1.20.1 Forge + TaCZ)

**Cattributes** (`modid: cattributes`) is an attribute, crit, modifier-queue, and hit/miss/streak tracking library for **Minecraft 1.20.1 (Forge)** with first-class **Timeless and Classics Zero (TaCZ)** and **melee** integration.

---

## 1. Setup & Dependency

### `META-INF/mods.toml`
```toml
[[dependencies.yourmod]]
modId="cattributes"
mandatory=true
versionRange="[0.1.0,)"
ordering="AFTER"
side="BOTH"
```

### `build.gradle`
Add the Cattributes jar (from Maven or `libs/`):
```groovy
dependencies {
    implementation fg.deobf("com.cylee.cattributes:cattributes:0.1.0")
}
```

---

## 2. Registered Attributes (`ModAttributes`)

All attributes are registered on every `LivingEntity` type and synced to clients automatically. Vanilla jump-crits are controlled by the `allowVanillaJumpCrits` gamerule (default `false`) and per-entity permanent/timed overrides (`JumpCrits`).

| Registry ID | Default | Range | Behavior |
| :--- | :---: | :---: | :--- |
| `cattributes:crit_chance` | `0.1` | `0.0 – 1.0` | Chance to crit (rolled once per shot/swing; shared across all shotgun pellets). |
| `cattributes:crit_damage` | `1.5` | `0.0 – 1024.0` | Damage multiplier on crit (also spawns crit particles & plays crit sound). |
| `cattributes:universal_damage_multiplier` | `1.0` | `0.0 – 1024.0` | Multiplies both gun and melee damage. |
| `cattributes:melee_damage_multiplier` | `1.0` | `0.0 – 1024.0` | Multiplies melee damage (combined multiplicatively with universal). |
| `cattributes:gun_damage_multiplier` | `1.0` | `0.0 – 1024.0` | Multiplies TaCZ gun damage (combined multiplicatively with universal). |
| `cattributes:rpm_multiplier` | `1.0` | `0.1 – 1024.0` | Scales semi/auto fire rate, burst shot delay, burst cooldown, manual-action bolt speed, and shoot/bolt animations. |
| `cattributes:reload_speed_multiplier` | `1.0` | `0.1 – 1024.0` | Scales reload duration (default, tactical, empty, shell-by-shell, and Lua-scripted reloads) and reload animations. |
| `cattributes:lifesteal` | `0.0` | `0.0 – 1024.0` | Heals the attacker by `postArmorDamage * lifesteal` on `LivingDamageEvent` (gun and melee). |
| `cattributes:lifesteal_cap` | `1024.0` | `0.0 – 1024.0` | Max HP healed from lifesteal per 20-tick window; excess healing is ignored until the window resets. |
| `cattributes:direct_hps` | `0.0` | `0.0 – ∞` | Uncapped direct HP/s healing (heals every 5 ticks; independent of `lifesteal_cap`). |

> **Damage formula on hit**:
> `baseDamage * (universalMult * specificMult) * (isCrit ? critDamage : 1.0)`

---

## 3. Queueing Attack Modifiers (`AttackModifierQueue`)

Modifiers can be queued per-entity across **three FIFO channels** (`AttackChannel`):
- **`GUN`**: Drained on TaCZ `GunFireEvent` (applies to every `EntityKineticBullet` spawned by that shot, including shotguns).
- **`MELEE`**: Drained on melee hit (`LivingHurtEvent`) **and** empty melee swings (`LeftClickEmpty`).
- **`UNIVERSAL`**: Drained alongside `GUN` on gun shots **and** alongside `MELEE` on melee hits/swings.

Because queues are keyed by `LivingEntity` UUID, switching between different guns or swords transfers queued modifiers to whichever matching attack happens first.

### Using `AttributeAttackModifier` (Any Attribute + Standard Operations)
Works with **any** Minecraft or third-party `Attribute` using `AttributeModifier.Operation` (`ADDITION`, `MULTIPLY_BASE`, `MULTIPLY_TOTAL`):

```java
import com.cylee.cattributes.api.AttackChannel;
import com.cylee.cattributes.api.AttackModifierQueue;
import com.cylee.cattributes.modifier.AttributeAttackModifier;
import com.cylee.cattributes.registry.ModAttributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;

// 1. Next gun shot gets +50% crit chance
AttackModifierQueue.queueNext(player, AttackChannel.GUN,
        new AttributeAttackModifier(ModAttributes.CRIT_CHANCE.get(), 0.5, Operation.ADDITION));

// 2. Shot 1 gets +50% crit chance, Shot 2 gets +10% crit chance
AttackModifierQueue.queueSequential(player, AttackChannel.GUN,
        new AttributeAttackModifier(ModAttributes.CRIT_CHANCE.get(), 0.5, Operation.ADDITION),
        new AttributeAttackModifier(ModAttributes.CRIT_CHANCE.get(), 0.1, Operation.ADDITION));

// 3. Next 3 attacks (gun or melee) get +50% total universal damage multiplier
AttackModifierQueue.queueForNextN(player, AttackChannel.UNIVERSAL, 3,
        new AttributeAttackModifier(ModAttributes.UNIVERSAL_DAMAGE_MULTIPLIER.get(), 0.5, Operation.MULTIPLY_TOTAL));

// 4. Target a specific future attack offset (0 = next, 1 = after that)
AttackModifierQueue.queueAtOffset(player, AttackChannel.MELEE, 1,
        new AttributeAttackModifier(ModAttributes.MELEE_DAMAGE_MULTIPLIER.get(), 0.25, Operation.ADDITION));

// 5. Override (set) an attribute for a single hit, or queue lifesteal with an independent cap
AttackModifierQueue.queueNext(player, AttackChannel.UNIVERSAL,
        LifestealOverrideModifier.bonus(0.25, 20.0)); // +25% lifesteal, independent 20 HP cap for this attack
AttackModifierQueue.queueNext(player, AttackChannel.GUN,
        LifestealOverrideModifier.exact(0.50, 30.0)); // exact 50% lifesteal, independent 30 HP cap for this attack
```

### Creating Custom Modifiers (`AttackModifier`)
External mods can add arbitrary behaviors (lifesteal, armor shred, ignite, refund on miss, etc.) without modifying Cattributes:

```java
public record LifestealModifier(float ratio) implements AttackModifier {
    public static final ResourceLocation ID = new ResourceLocation("yourmod", "lifesteal");

    @Override
    public ResourceLocation getId() {
        return ID;
    }

    @Override
    public void onHitPost(AttackContext context, AttackHitContext hit) {
        if (hit.getAttacker() != null) {
            hit.getAttacker().heal(hit.getDamage() * ratio);
        }
    }

    @Override
    public AttackModifier merge(AttackModifier other) {
        if (other instanceof LifestealModifier o) {
            return new LifestealModifier(this.ratio + o.ratio);
        }
        return other;
    }
}
```

#### `AttackModifier` Lifecycle Hooks
| Hook | When It Runs |
| :--- | :--- |
| `onAttackPrepare(AttackContext)` | Immediately after draining queued modifiers, **before** crit rolling and stat computation. |
| `onBulletSpawn(AttackContext, EntityKineticBullet)` | When each `EntityKineticBullet` joins the server level (called once per shotgun pellet). |
| `onHitPre(AttackContext, AttackHitContext)` | Before damage is finalized (`EntityHurtByGunEvent.Pre` or `LivingHurtEvent`). Call `hit.setDamage(...)` here. |
| `onHitPost(AttackContext, AttackHitContext)` | After damage is applied (`EntityHurtByGunEvent.Post` or `LivingDamageEvent`). |
| `onMiss(AttackContext)` | When a gun shot expires with 0 hits across all pellets, or on melee `LeftClickEmpty`. |

You can also read any attribute's computed per-attack value inside your hooks via `context.getStatValue(attribute)`, or share custom values across mods using `AttackDataKey.of(id, Class<T>)` with `context.setData(...)` / `context.getData(...)`.

---

## 4. Magazine & Reload Modifiers (`MagazineModifierQueue`)

Magazine modifiers pair any `AttackModifier` with a **`MagCondition`** predicate and can be queued either **on a `LivingEntity`** (transfers to whichever gun reloads first) or **on a specific gun `ItemStack`**.

### Built-In `MagCondition`s
- `MagCondition.always()` — entire magazine
- `MagCondition.firstPercent(0.25)` — first 25% of shots in the loaded magazine
- `MagCondition.lastPercent(0.25)` — last 25% of remaining rounds in the magazine
- `MagCondition.firstNRounds(5)` — first 5 shots in the loaded magazine
- `MagCondition.lastNRounds(10)` — last 10 remaining rounds in the magazine

### Examples
```java
import com.cylee.cattributes.api.mag.MagCondition;
import com.cylee.cattributes.api.mag.MagazineModifier;
import com.cylee.cattributes.api.mag.MagazineModifierQueue;

// Next reload (whichever gun the player reloads first) has +35% reload speed
MagazineModifierQueue.queueNextReload(player,
        new AttributeAttackModifier(ModAttributes.RELOAD_SPEED_MULTIPLIER.get(), 0.35, Operation.ADDITION));

// First 25% of the next reloaded magazine has +50% gun damage
MagazineModifierQueue.queueNextMag(player, new MagazineModifier(
        new AttributeAttackModifier(ModAttributes.GUN_DAMAGE_MULTIPLIER.get(), 0.5, Operation.ADDITION),
        MagCondition.firstPercent(0.25)
));

// Last 10 rounds of the currently held gun's magazine have +25% RPM (synced to client automatically)
MagazineModifierQueue.addCurrentMag(player.getMainHandItem(), new MagazineModifier(
        new AttributeAttackModifier(ModAttributes.RPM_MULTIPLIER.get(), 0.25, Operation.ADDITION),
        MagCondition.lastNRounds(10)
));
```

- Once a `NEXT_MAG` buff transfers onto a gun on reload completion, it lives on that gun's `ItemStack` NBT—so swapping weapons and switching back preserves it, and client-side RPM/animation scaling works automatically.
- If a reload is cancelled before any ammo is fed, `NEXT_MAG` stays queued for the next completed reload.

---

## 5. Events & Streak Tracking

All events are posted server-side on `MinecraftForge.EVENT_BUS` and cover **both TaCZ guns and melee**.

### Events
- **`AttackHitEvent.Pre` / `AttackHitEvent.Post`**: Fires on every gun or melee hit. Exposes `getContext()`, `getHit()`, `getAttacker()`, `isCrit()`, and `getStreaks()`.
- **`AttackCritEvent`**: Fires once per critting attack (gun or melee; fires once even if multiple shotgun pellets hit).
- **`AttackMissEvent`**: Fires when a gun shot misses (all pellets gone with 0 entity hits) or on melee `LeftClickEmpty`. Exposes `getPreviousStreaks()` (streaks right before the miss reset them).

### Querying Streaks (`AttackStreaks`)
```java
AttackStreakSnapshot streaks = AttackStreaks.get(player);
int hits         = streaks.consecutiveHits();           // gun + melee combined, resets on miss
int crits        = streaks.consecutiveCrits();          // resets on non-crit hit or miss
int targetHits   = streaks.hitsOn(targetEntity);        // resets on miss or target switch
int targetCrits  = streaks.critsOn(targetEntity);       // resets on non-crit, miss, or target switch
```

### Example: Stacking Perk Using Events + Queues
```java
@SubscribeEvent
public void onAttackHit(AttackHitEvent.Post event) {
    LivingEntity attacker = event.getAttacker();
    if (attacker == null) return;

    // Every 3rd consecutive hit on the same target guarantees +50% crit chance on the next attack
    if (event.getStreaks().hitsOn(event.getHit().getTarget()) == 3) {
        AttackModifierQueue.queueNext(attacker, AttackChannel.UNIVERSAL,
                new AttributeAttackModifier(ModAttributes.CRIT_CHANCE.get(), 0.5, Operation.ADDITION));
    }
}

@SubscribeEvent
public void onCrit(AttackCritEvent event) {
    // 2 consecutive crits -> +35% reload speed on next reload
    if (event.getAttacker() != null && event.getStreaks().consecutiveCrits() == 2) {
        MagazineModifierQueue.queueNextReload(event.getAttacker(),
                new AttributeAttackModifier(ModAttributes.RELOAD_SPEED_MULTIPLIER.get(), 0.35, Operation.ADDITION));
    }
}

@SubscribeEvent
public void onMiss(AttackMissEvent event) {
    int lostHits = event.getPreviousStreaks().consecutiveHits();
    // React to broken streak...
}
```

---

## 6. Timed Attributes (`TimedAttributes`)

Apply temporary transient attribute modifiers to any entity for a duration in seconds (automatically removed when expired):

```java
// +2 HP/s direct healing for 6 seconds (stackable)
TimedAttributes.apply(player, ModAttributes.DIRECT_HPS.get(), 2.0, Operation.ADDITION, 6.0);

// +50% RPM for 10 seconds with a refreshable key (re-applying resets timer instead of stacking)
TimedAttributes.apply(player, ModAttributes.RPM_MULTIPLIER.get(), 0.5, Operation.ADDITION, 10.0, "yourmod:overdrive");
```

---

## 7. In-Game Commands (Permission Level 2)

Operations match vanilla Minecraft's attribute command names: `add_value`, `add_multiplied_base`, `add_multiplied_total`. Queue and magazine commands also support `set` (overrides the attribute for that attack/mag; on `cattributes:lifesteal_cap` this also sets an independent per-attack cap).

```mcfunction
# Queue attack modifiers
/cattributes queue <targets> <gun|melee|universal> <attribute> <add_value|add_multiplied_base|add_multiplied_total|set> <value>
/cattributes queue <targets> <channel> <attribute> <operation> <value> offset <offset>
/cattributes queue <targets> <channel> <attribute> <operation> <value> count <count>
/cattributes clear <targets>

# Queue magazine / reload modifiers
/cattributes mag <targets> <current_mag|next_mag|next_reload> <attribute> <operation> <value>
/cattributes mag <targets> <scope> <attribute> <operation> <value> first_percent <0.0-1.0>
/cattributes mag <targets> <scope> <attribute> <operation> <value> last_percent <0.0-1.0>
/cattributes mag <targets> <scope> <attribute> <operation> <value> first_rounds <n>
/cattributes mag <targets> <scope> <attribute> <operation> <value> last_rounds <n>
/cattributes clear_mag <targets>

# Timed attribute modifiers (e.g. +2 HP/s for 6 seconds)
/cattributes timed <targets> <attribute> <operation> <value> <seconds> [key]
/cattributes timed @s cattributes:direct_hps add_value 2 6
/cattributes clear_timed <targets>

# Vanilla jump crits (gamerule + per-entity permanent/timed overrides)
/gamerule allowVanillaJumpCrits <true|false>
/cattributes jump_crits <targets> <true|false>
/cattributes jump_crits <targets> <true|false> <seconds> [key]
/cattributes jump_crits <targets> reset

# Cleanse all negative (HARMFUL) status effects
/cattributes cleanse <targets>
```
