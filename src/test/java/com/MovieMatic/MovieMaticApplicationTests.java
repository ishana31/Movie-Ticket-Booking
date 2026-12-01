package com.MovieMatic;

import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringApplication;

class MovieMaticApplicationTests {

	@Test
	void contextLoads() {
		try {
			SpringApplication app = new SpringApplication(MovieMaticApplication.class);
			app.run();
		} catch (Throwable t) {
			System.err.println("=== ROOT CAUSE START ===");
			Throwable cur = t;
			while (cur != null) {
				System.err.println(cur.getClass().getName() + ": " + cur.getMessage());
				for (StackTraceElement ste : cur.getStackTrace()) {
					if (ste.getClassName().contains("MovieMatic")) {
						System.err.println("  at " + ste);
					}
				}
				cur = cur.getCause();
			}
			System.err.println("=== ROOT CAUSE END ===");
			throw new RuntimeException("Spring context failed", t);
		}
	}

}
