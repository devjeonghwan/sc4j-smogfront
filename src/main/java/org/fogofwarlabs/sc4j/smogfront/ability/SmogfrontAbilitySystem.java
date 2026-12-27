package org.fogofwarlabs.sc4j.smogfront.ability;

import org.fogofwarlabs.sc4j.base.exception.Exceptions;
import org.fogofwarlabs.sc4j.engine.ability.AbilityEffect;
import org.fogofwarlabs.sc4j.engine.ability.AbilitySystem;
import org.fogofwarlabs.sc4j.engine.ability.StandardAbilitySystem;
import org.fogofwarlabs.sc4j.engine.action.ActionVerdict;
import org.fogofwarlabs.sc4j.engine.content.definition.UnitProperties;
import org.fogofwarlabs.sc4j.engine.content.type.OrderType;
import org.fogofwarlabs.sc4j.engine.content.type.UnitType;
import org.fogofwarlabs.sc4j.engine.entity.Unit;
import org.fogofwarlabs.sc4j.engine.game.Game;
import org.fogofwarlabs.sc4j.engine.order.OrderTarget;
import org.fogofwarlabs.sc4j.smogfront.content.SmogfrontContent;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Map;

/**
 * The engine default ability system ({@link StandardAbilitySystem}) with the effects the ability orders name
 * ({@link AbilityProperties#EFFECT}) and the queries the command card and the computer players ask before a target is chosen.
 */
public final class SmogfrontAbilitySystem extends StandardAbilitySystem {
    /**
     * Creates a {@link SmogfrontAbilitySystem} instance in which every order of the content that names an effect has that effect.
     *
     * @param content the game's content
     * @param effects the effects by the names the ability orders give
     * @return the created {@link SmogfrontAbilitySystem} instance
     * @throws IllegalStateException if an ability names an unknown effect
     */
    public static @NotNull SmogfrontAbilitySystem create(@NotNull SmogfrontContent content,
                                                         @NotNull Map<@NotNull String, @NotNull AbilityEffect> effects) {
        Builder builder = new Builder();

        for (OrderType order : content.getOrderTypes()) {
            String name = content.findValue(order, AbilityProperties.EFFECT);

            if (name == null || name.isEmpty()) {
                continue;
            }

            AbilityEffect effect = effects.get(name);

            if (effect == null) {
                throw Exceptions.newIllegalStateException("The ability {0} names the unknown effect {1}.", order.getId(), name);
            }

            builder.setEffect(order, effect);
        }

        return new SmogfrontAbilitySystem(builder);
    }

    /**
     * Returns the ability system of a game of this kind.
     *
     * @param game the game
     * @return the ability system of the game
     * @throws IllegalStateException if the ability system of the game is of another kind
     */
    public static @NotNull SmogfrontAbilitySystem of(@NotNull Game game) {
        if (game.getSystem(AbilitySystem.KEY) instanceof SmogfrontAbilitySystem abilities) {
            return abilities;
        }

        throw Exceptions.newIllegalStateException("The ability system of the game is of another kind: {0}",
                                                  game.getSystem(AbilitySystem.KEY).getClass().getName());
    }

    /**
     * Checks whether an order type is an ability.
     *
     * @param game  the game
     * @param order the order type
     * @return {@code true} if the order type names an effect, {@code false} otherwise
     */
    public static boolean isAbility(@NotNull Game game, @NotNull OrderType order) {
        return !game.getContent().getTable(OrderType.KIND).get(AbilityProperties.EFFECT, order).isEmpty();
    }

    /**
     * Returns the abilities of a unit type.
     *
     * @param game the game
     * @param type the unit type
     * @return the abilities in the order the type lists them, empty for a type without abilities
     */
    public static @NotNull List<@NotNull OrderType> getAbilities(@NotNull Game game, @NotNull UnitType type) {
        List<OrderType> abilities = game.getContentDefinition().getDefinition(type).get(UnitProperties.ABILITIES);

        return abilities != null ? abilities : List.of();
    }


    private SmogfrontAbilitySystem(@NotNull Builder builder) {
        super(builder);
    }

    /**
     * Checks whether a unit may use an ability, whatever the target.
     *
     * @param caster  the unit
     * @param ability the ability order
     * @return {@link ActionVerdict#ALLOWED} if only the target is open, else why the unit may not use the ability
     * @throws IllegalStateException if the system is not attached
     */
    public @NotNull ActionVerdict checkReady(@NotNull Unit caster, @NotNull OrderType ability) {
        ActionVerdict verdict = this.check(caster, ability, OrderTarget.NONE);

        return verdict == ActionVerdict.INVALID_TARGET ? ActionVerdict.ALLOWED : verdict;
    }

    /**
     * Checks whether an ability of a caster takes effect on a unit: the unit is in the game on the map, has a type and an owner, and the
     * ability's target filter selects its type and the relation of its owner to the caster's owner; a filter without relations selects enemies.
     *
     * @param caster  the unit that uses the ability
     * @param ability the ability order type
     * @param unit    the unit
     * @return {@code true} if the ability takes effect on the unit, {@code false} otherwise
     * @throws IllegalArgumentException if the ability is not registered in the game content
     * @throws IllegalStateException    if the system is not attached
     */
    @Override
    public boolean isSelected(@NotNull Unit caster, @NotNull OrderType ability, @NotNull Unit unit) {
        return super.isSelected(caster, ability, unit);
    }
}
