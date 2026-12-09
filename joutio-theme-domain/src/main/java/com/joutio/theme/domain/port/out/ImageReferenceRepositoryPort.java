package com.joutio.theme.domain.port.out;

import com.joutio.theme.domain.query.ImageReferenceCount;

import java.util.List;
import org.jmolecules.architecture.hexagonal.SecondaryPort;

/**
 * Utilisations des URL d'images dans les read models de theme (vignette, bannière, pictogramme de sujet,
 * illustration de question), pour la console des médias.
 */
@SecondaryPort
public interface ImageReferenceRepositoryPort {

    /** Un compteur par URL trouvée ; une URL inconnue n'est pas rendue. */
    List<ImageReferenceCount> countByImageUrls(List<String> imageUrls);
}
