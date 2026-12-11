package com.thurein.codebase.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;

/** Enables @Async so indexing can run on a background thread (see IndexingWorker). */
@Configuration
@EnableAsync
public class AsyncConfig {
}
