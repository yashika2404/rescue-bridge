package com.lifesync.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.util.ArrayList;
import java.util.List;

@Configuration
@ConfigurationProperties(prefix = "lifesync")
public class AppProperties {

    private Cors cors = new Cors();
    private Jwt jwt = new Jwt();
    private Matching matching = new Matching();
    private EmergencyConfig emergency = new EmergencyConfig();
    private BloodDonorConfig bloodDonor = new BloodDonorConfig();
    private GeminiConfig gemini = new GeminiConfig();
    private FirebaseConfig firebase = new FirebaseConfig();
    private SeedConfig seed = new SeedConfig();

    public Cors getCors() { return cors; }
    public void setCors(Cors cors) { this.cors = cors; }
    public Jwt getJwt() { return jwt; }
    public void setJwt(Jwt jwt) { this.jwt = jwt; }
    public Matching getMatching() { return matching; }
    public void setMatching(Matching matching) { this.matching = matching; }
    public EmergencyConfig getEmergency() { return emergency; }
    public void setEmergency(EmergencyConfig emergency) { this.emergency = emergency; }
    public BloodDonorConfig getBloodDonor() { return bloodDonor; }
    public void setBloodDonor(BloodDonorConfig bloodDonor) { this.bloodDonor = bloodDonor; }
    public GeminiConfig getGemini() { return gemini; }
    public void setGemini(GeminiConfig gemini) { this.gemini = gemini; }
    public FirebaseConfig getFirebase() { return firebase; }
    public void setFirebase(FirebaseConfig firebase) { this.firebase = firebase; }
    public SeedConfig getSeed() { return seed; }
    public void setSeed(SeedConfig seed) { this.seed = seed; }

    public static class Cors {
        private List<String> allowedOrigins = new ArrayList<>(List.of("http://localhost:5173"));
        public List<String> getAllowedOrigins() { return allowedOrigins; }
        public void setAllowedOrigins(List<String> allowedOrigins) { this.allowedOrigins = allowedOrigins; }
    }

    public static class Jwt {
        private String secret;
        private long expirationMs = 86400000L;
        public String getSecret() { return secret; }
        public void setSecret(String secret) { this.secret = secret; }
        public long getExpirationMs() { return expirationMs; }
        public void setExpirationMs(long expirationMs) { this.expirationMs = expirationMs; }
    }

    public static class Matching {
        private Weights weights = new Weights();
        private long assignmentTimeoutSeconds = 120;
        private long reassignmentCheckMs = 15000;
        private int maxActiveAssignments = 3;

        public Weights getWeights() { return weights; }
        public void setWeights(Weights weights) { this.weights = weights; }
        public long getAssignmentTimeoutSeconds() { return assignmentTimeoutSeconds; }
        public void setAssignmentTimeoutSeconds(long assignmentTimeoutSeconds) { this.assignmentTimeoutSeconds = assignmentTimeoutSeconds; }
        public long getReassignmentCheckMs() { return reassignmentCheckMs; }
        public void setReassignmentCheckMs(long reassignmentCheckMs) { this.reassignmentCheckMs = reassignmentCheckMs; }
        public int getMaxActiveAssignments() { return maxActiveAssignments; }
        public void setMaxActiveAssignments(int maxActiveAssignments) { this.maxActiveAssignments = maxActiveAssignments; }

        public static class Weights {
            private double skill = 0.40;
            private double proximity = 0.30;
            private double availability = 0.20;
            private double reliability = 0.10;
            public double getSkill() { return skill; }
            public void setSkill(double skill) { this.skill = skill; }
            public double getProximity() { return proximity; }
            public void setProximity(double proximity) { this.proximity = proximity; }
            public double getAvailability() { return availability; }
            public void setAvailability(double availability) { this.availability = availability; }
            public double getReliability() { return reliability; }
            public void setReliability(double reliability) { this.reliability = reliability; }
        }
    }

    public static class EmergencyConfig {
        private double duplicateRadiusMeters = 250.0;
        private int duplicateWindowMinutes = 30;
        public double getDuplicateRadiusMeters() { return duplicateRadiusMeters; }
        public void setDuplicateRadiusMeters(double duplicateRadiusMeters) { this.duplicateRadiusMeters = duplicateRadiusMeters; }
        public int getDuplicateWindowMinutes() { return duplicateWindowMinutes; }
        public void setDuplicateWindowMinutes(int duplicateWindowMinutes) { this.duplicateWindowMinutes = duplicateWindowMinutes; }
    }

    public static class BloodDonorConfig {
        private int minIntervalDays = 90;
        public int getMinIntervalDays() { return minIntervalDays; }
        public void setMinIntervalDays(int minIntervalDays) { this.minIntervalDays = minIntervalDays; }
    }

    public static class GeminiConfig {
        private String apiKey = "";
        private String model = "gemini-2.0-flash";
        public String getApiKey() { return apiKey; }
        public void setApiKey(String apiKey) { this.apiKey = apiKey; }
        public String getModel() { return model; }
        public void setModel(String model) { this.model = model; }
        public boolean isConfigured() {
            return apiKey != null && !apiKey.isBlank();
        }
    }

    public static class FirebaseConfig {
        private boolean enabled = false;
        private String serverKey = "";
        public boolean isEnabled() { return enabled; }
        public void setEnabled(boolean enabled) { this.enabled = enabled; }
        public String getServerKey() { return serverKey; }
        public void setServerKey(String serverKey) { this.serverKey = serverKey; }
        public boolean isConfigured() {
            return enabled && serverKey != null && !serverKey.isBlank();
        }
    }

    public static class SeedConfig {
        private boolean demoAccounts = true;
        public boolean isDemoAccounts() { return demoAccounts; }
        public void setDemoAccounts(boolean demoAccounts) { this.demoAccounts = demoAccounts; }
    }
}
