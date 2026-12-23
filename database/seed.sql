-- =====================================================================
-- KaamConnect Reference Seed Data (15 Service Categories with Fair Rates)
-- Note: The Spring Boot app also auto-seeds users, workers, encrypted
--       bookings, reviews, and incentive records via DataInitializer.java
--       so AES-256-GCM ciphertexts and BCrypt hashes are always valid.
-- =====================================================================
USE kaamconnect;

INSERT IGNORE INTO service_categories
    (category_name, description, icon_class, min_hourly_rate, max_hourly_rate, billing_method, min_booking_hours)
VALUES
    ('Plumber', 'Pipe leak repairs, tap fittings, bathroom fixtures, tank cleaning & blockages.', 'bi-droplet-half', 200.00, 400.00, 'Usually charged per visit/job (₹200–₹500 for minor leaks or tap fixes).', 1),
    ('Electrician', 'Switchboards, ceiling fans, LED lighting, MCB trips, inverter setup & wiring.', 'bi-lightning-charge-fill', 200.00, 400.00, 'Charged per point/task (₹150–₹350 for switches, fans, or minor wiring).', 1),
    ('House Painter', 'Interior & exterior painting, putty, damp-proofing, texture walls & polish.', 'bi-paint-bucket', 100.00, 175.00, 'Typically billed per sq. ft. (₹12–₹35/sq. ft. with material) or daily wage (₹800–₹1,400/day).', 2),
    ('AC Technician', 'Split/window AC servicing, foam-jet cleaning, gas top-up & PCB troubleshooting.', 'bi-snow2', 300.00, 600.00, 'Charged per service/task (₹315–₹625 for inspection or foam-jet cleaning; gas refills extra).', 1),
    ('Vehicle Mechanic', 'Doorstep two-wheeler & car servicing, battery jumpstart, brakes & diagnostics.', 'bi-wrench-adjustable-circle', 200.00, 500.00, 'Billed per job/service (₹250–₹500 for basic two-wheeler labour; ₹500–₹1,500+ for cars).', 1),
    ('Construction Worker', 'Masonry, plastering, tile laying, concrete repair & renovation helpers.', 'bi-bricks', 75.00, 150.00, 'Strictly billed as a daily shift (₹600–₹800/day for helpers; ₹900–₹1,200/day for masons).', 4),
    ('House Cleaning', 'Deep kitchen & bathroom cleaning, sofa shampooing, move-in/move-out sanitizing.', 'bi-stars', 150.00, 300.00, 'Billed per session/room or full-home deep cleaning package (₹1,500–₹4,000+ per home).', 2),
    ('Driver', 'On-demand city & outstation drivers for manual, automatic & luxury vehicles.', 'bi-car-front-fill', 150.00, 250.00, 'Minimum 2-to-4-hour booking slab (e.g., ₹300–₹500 for the first 2–4 hours).', 2),
    ('Gardener', 'Lawn mowing, terrace garden upkeep, pruning, repotting & seasonal planting.', 'bi-flower1', 100.00, 200.00, 'Commonly hired on a half-day/full-day basis (₹600–₹1,000/day) or monthly visits.', 2),
    ('Computer Technician', 'Laptop/desktop troubleshooting, OS installs, SSD upgrades & Wi-Fi networking.', 'bi-pc-display-horizontal', 250.00, 500.00, 'Billed per visit/diagnosis (₹300–₹600 for software/OS fixes; hardware parts extra).', 1),
    ('Carpenter', 'Modular kitchen hinges, door locks, wardrobe repair & custom woodwork.', 'bi-hammer', 200.00, 450.00, 'Charged per repair job or daily shift (₹900–₹1,500/day for skilled carpenters).', 1),
    ('Cook', 'Daily home meals, South & North Indian cooking, diet prep & small gatherings.', 'bi-egg-fried', 150.00, 300.00, 'Billed per meal/session or monthly household plan agreed before starting.', 2),
    ('Tailor', 'Doorstep blouse stitching, suit alterations, curtains & custom fitting.', 'bi-scissors', 150.00, 350.00, 'Charged per garment stitching or alteration with upfront measurement quote.', 1),
    ('Appliance Repair', 'Washing machine, fridge, microwave, RO purifier & geyser repair.', 'bi-cpu', 250.00, 500.00, 'Inspection charge ₹249–₹499; genuine spare parts billed separately with bill.', 1),
    ('Other Services', 'Shifting help, TV wall mounting, pest prep, welding & custom home tasks.', 'bi-grid-3x3-gap-fill', 150.00, 400.00, 'Custom upfront estimate agreed transparently inside encrypted booking chat.', 1);
