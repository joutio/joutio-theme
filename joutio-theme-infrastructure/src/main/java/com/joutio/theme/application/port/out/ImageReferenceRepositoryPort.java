package com.joutio.theme.application.port.out;

import com.joutio.theme.domain.query.ImageReferenceCount;
import org.jmolecules.architecture.hexagonal.SecondaryPort;

import java.util.List;

/**
 * Utilisations des URL d'images dans les read models de theme (vignette, bannière, pictogramme de sujet,
 * illustration de question), pour la console des médias.
 */
@SecondaryPort
public interface ImageReferenceRepositoryPort {

    /** Un compteur par URL trouvée ; une URL inconnue n'est pas rendue. */
    List<ImageReferenceCount> countByImageUrls(List<String> imageUrls);
}
