package com.joutio.theme.domain.identifier;

import com.joutio.microservice.core.domain.constant.JoutioConstants;
import com.joutio.microservice.core.domain.exception.IdentifierProblems;
import org.jmolecules.ddd.types.Identifier;
import org.jspecify.annotations.NonNull;

/** Identifiant d'un joueur, celui de son compte chez identity. Jamais nul ni vide ; sérialisé comme sa valeur, {@link #toString()} sert au routage d'Axon. */
public record PlayerIdentifier(String value) implements Identifier {

    public PlayerIdentifier {
        IdentifierProblems.requireValue(value, PlayerIdentifier.class);
    }

    /** Le compte système (seed, politiques, suppression de compte), qui a tous les droits. */
    public static PlayerIdentifier system() {
        return new PlayerIdentifier(JoutioConstants.SYSTEM_USER_ID);
    }

    /** Désigne le compte système (sans préfixe {@code is} : Jackson en ferait une seconde propriété). */
    public boolean designatesSystem() {
        return JoutioConstants.SYSTEM_USER_ID.equals(value);
    }

    @NonNull
    @Override
    public String toString() {
        return value;
    }
}
