package com.joutio.theme.infrastructure.out.persistence.adapter;

import com.joutio.theme.domain.port.out.ImageReferenceRepositoryPort;
import com.joutio.theme.domain.query.ImageReferenceCount;
import com.joutio.theme.infrastructure.out.persistence.entity.QuestionJpaEntity;
import com.joutio.theme.infrastructure.out.persistence.entity.TopicJpaEntity;
import com.joutio.theme.infrastructure.out.persistence.repository.QuestionJpaRepository;
import com.joutio.theme.infrastructure.out.persistence.repository.TopicJpaRepository;
import org.jmolecules.architecture.hexagonal.SecondaryAdapter;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Combien de sujets (vignette, bannière, pictogramme) et de questions utilisent chaque image. */
@Component
@SecondaryAdapter
public class ImageReferenceRepositoryAdapter implements ImageReferenceRepositoryPort {

    private final TopicJpaRepository topics;
    private final QuestionJpaRepository questions;

    public ImageReferenceRepositoryAdapter(TopicJpaRepository topics, QuestionJpaRepository questions) {
        this.topics = topics;
        this.questions = questions;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ImageReferenceCount> countByImageUrls(List<String> imageUrls) {
        Map<String, Long> counts = new LinkedHashMap<>();
        for (String imageUrl : imageUrls) {
            counts.put(imageUrl, 0L);
        }
        if (!imageUrls.isEmpty()) {
            for (TopicJpaEntity topic : topics.findByImageUrlIn(imageUrls)) {
                counts.merge(topic.getImageUrl(), 1L, Long::sum);
            }
            for (TopicJpaEntity topic : topics.findByBannerUrlIn(imageUrls)) {
                counts.merge(topic.getBannerUrl(), 1L, Long::sum);
            }
            for (TopicJpaEntity topic : topics.findByPictogramUrlIn(imageUrls)) {
                counts.merge(topic.getPictogramUrl(), 1L, Long::sum);
            }
            for (QuestionJpaEntity question : questions.findByImageUrlIn(imageUrls)) {
                counts.merge(question.getImageUrl(), 1L, Long::sum);
            }
        }
        List<ImageReferenceCount> result = new ArrayList<>();
        for (Map.Entry<String, Long> count : counts.entrySet()) {
            result.add(new ImageReferenceCount(count.getKey(), count.getValue()));
        }
        return result;
    }
}
