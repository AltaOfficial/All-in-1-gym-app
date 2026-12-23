package com.strive.app.search;

import org.hibernate.search.backend.lucene.analysis.LuceneAnalysisConfigurationContext;
import org.hibernate.search.backend.lucene.analysis.LuceneAnalysisConfigurer;

/** Decides which words count as the same in food search. Rebuild the index after changing this. */
public class FoodAnalysisConfigurer implements LuceneAnalysisConfigurer {

    public static final String FOOD = "food";

    @Override
    public void configure(LuceneAnalysisConfigurationContext context) {
        context.analyzer(FOOD).custom()
                .tokenizer("standard")
                .tokenFilter("lowercase")
                .tokenFilter("asciiFolding") // crème = creme
                .tokenFilter("snowballPorter").param("language", "English"); // eggs = egg
    }
}
