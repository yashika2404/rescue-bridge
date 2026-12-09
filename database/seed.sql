-- ==============================================================================
-- Rescue Bridge Reference Seed Data (Skills & Emergency Categories)
-- Demo accounts are seeded automatically on startup by DataInitializer when
-- lifesync.seed.demo-accounts=true (using BCrypt password hashing).
-- ==============================================================================

USE lifesync_db;

INSERT IGNORE INTO volunteer_skills (code, name, description) VALUES
('FIRST_AID', 'First Aid & CPR', 'Certified basic life support, CPR, and wound stabilization'),
('PARAMEDIC', 'Medical / Paramedic Support', 'Medical triage, vitals monitoring, and clinical first response'),
('TRAUMA_CARE', 'Trauma & Accident Response', 'Road accident stabilization and trauma scene safety'),
('RESCUE_OPS', 'Search & Rescue Operations', 'Disaster evacuation, flood/fire/structural community rescue'),
('DEFENSIVE_DRIVING', 'Emergency Transport Driving', 'Safe urgent community patient/citizen transport'),
('PATIENT_TRANSPORT', 'Patient Mobility Assistance', 'Wheelchair/stretcher assistance and hospital drop-off'),
('BLOOD_COORDINATION', 'Blood Donor & Logistics', 'Urgent blood bank coordination and donor mobilization'),
('DISASTER_RELIEF', 'Disaster Relief & Supplies', 'Shelter setup, relief distribution, and crowd coordination'),
('COMMUNITY_SUPPORT', 'General Community Assistance', 'Elder support, utility help, and neighborhood coordination');

INSERT IGNORE INTO emergency_categories (code, name, description, default_severity, active) VALUES
('MEDICAL_EMERGENCY', 'Medical Emergency', 'Urgent medical support coordination while professional EMS is contacted.', 'CRITICAL', 1),
('ROAD_ACCIDENT', 'Road Accident', 'Traffic collision scene coordination, traffic safety, and first-aid support.', 'CRITICAL', 1),
('BLOOD_REQUIREMENT', 'Blood Requirement', 'Urgent blood unit coordination and nearby eligible donor mobilization.', 'HIGH', 1),
('EMERGENCY_TRANSPORT', 'Emergency Transportation', 'Urgent community ride assistance to clinics or safe zones (not an ambulance substitute).', 'HIGH', 1),
('DISASTER_ASSISTANCE', 'Disaster Assistance', 'Flood, storm, fire evacuation, and disaster relief coordination.', 'CRITICAL', 1),
('FIRST_AID_ASSISTANCE', 'First-Aid Assistance', 'Immediate non-critical first aid, CPR, or injury stabilization.', 'HIGH', 1),
('GENERAL_COMMUNITY_HELP', 'General Community Help', 'Neighborhood safety, stranded citizen help, or urgent community assistance.', 'MEDIUM', 1);
