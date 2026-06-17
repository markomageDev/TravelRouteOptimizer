package org.example.touristrouteplanner;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@SpringBootApplication
public class TouristRoutePlannerApplication {
    public static void main(String[] args) {
        SpringApplication.run(TouristRoutePlannerApplication.class, args);
    }
}

@Component
class StartupLogger {
    @Value("${makcorps.api_key:}")
    private String makcorpsApiKey;

    @Value("${makcorps.base_url:https://api.makcorps.com}")
    private String makcorpsBaseUrl;

    @EventListener(ApplicationReadyEvent.class)
    public void onStartup() {
        System.out.println("\n" + "=".repeat(80));
        System.out.println("🚀 TOURIST ROUTE PLANNER STARTUP");
        System.out.println("=".repeat(80));

        if (makcorpsApiKey == null || makcorpsApiKey.isEmpty()) {
            System.err.println("❌ MAKCORPS_API_KEY is NOT SET or is EMPTY!");
            System.err.println("   Hotel search will NOT work");
            System.err.println("   Make sure your .env file has: MAKCORPS_API_KEY=your_key_here");
        } else {
            String maskedKey = makcorpsApiKey.substring(0, Math.min(5, makcorpsApiKey.length())) + "***";
            System.out.println("✅ Makcorps API Key: " + maskedKey + " (loaded)");
            System.out.println("   Base URL: " + makcorpsBaseUrl);
        }
        System.out.println("=".repeat(80) + "\n");
    }
}
