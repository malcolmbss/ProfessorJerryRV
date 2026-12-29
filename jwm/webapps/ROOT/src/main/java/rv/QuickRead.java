package rv;

import java.util.List;

public record QuickRead(String id, String headingId, String category, String title, String summary,
                        String image, String alt, boolean published, List<String> terms) {
    public static final String INDEX = "/quick-reads.html";
    public String path() { return "/quick-reads/" + id + ".html"; }
    public String imagePath() { return "/assets/images/" + image; }

    public static final List<QuickRead> ALL = List.of(
        new QuickRead("rv-language", "rv-language-heading", "Getting Started",
            "Does RVing Come With a New Language?",
            "Why would a motorhome owner bring a toad? Decode the RV terms you’ll hear at the dealership and around the campground.",
            "rv-glossary-dealership.png", "A shopper trying to follow a salesman’s RV terminology", true,
            List.of("toad","stinky-slinky","boondocking")),
        new QuickRead("rv-rated-smoke-detectors", "smoke-heading", "RV Safety",
            "Why RV-Rated Smoke Detectors Matter",
            "Can you tell whether your smoke detector was built for life on the road? Learn where to look for the RV rating and what to check on your detector.",
            "rv-smoke-alarm-header.png", "Smoke detector with the question RV-Rated?", true,
            List.of("smoke-detector","co-propane-detector","fire-extinguisher")),
        new QuickRead("rv-water-heater-anode-rods", "anode-heading", "RV Maintenance",
            "What Is an Anode Rod, and Why Should I Care?",
            "Compare a new anode rod with a worn one and learn how the rod protects the steel tank in an RV water heater.",
            "rv-anode-rods-header.png", "A new anode rod beside one worn down to its core", true,
            List.of("anode-rod","fresh-water-tank","winterize")),
        new QuickRead("dangerous-rv-pedestal", "pedestal-heading", "RV Electrical",
            "Is This the Most Dangerous Pedestal You Could Plug Into?",
            "Which campsite power pedestal would you choose? Look at the photos and find out why a clean exterior can hide electrical problems.",
            "03-all-outlets-burned.png", "Three burned outlets on a campground power pedestal", true,
            List.of("power-pedestal","shore-power","ems")),
        new QuickRead("rv-theft-and-burglary", "rv-theft-heading", "RV Security",
            "Is My RV at Risk of Being Stolen or Burglarized?",
            "A look ahead at protecting your RV from theft and break-ins at home, in storage and on the road.",
            "claws.png", "Wheel locks on a travel trailer", false,
            List.of("vin","travel-trailer")),
        new QuickRead("how-level-do-i-really-need-to-be", "rv-leveling-heading", "Campsite Setup",
            "How Level Do I Really Need to Be?",
            "The bubble is a little off center. Do you reach for another leveling block or pull out the lawn chairs?",
            "how-level-do-i-really-need-to-be.png", "A travel trailer tilted sideways and nose down on a ridiculously steep lakeside campsite", false,
            List.of("leveling-blocks","leveling-jacks","stabilizer-jacks")),
        new QuickRead("towing-with-a-smaller-truck", "towing-with-a-smaller-truck-heading", "Towing",
            "What If I Don't Have a Really Large Truck for Towing?",
            "How to start narrowing down your travel trailer choices with the truck you already own.",
            "towing-capacity.png", "RV towing capacity illustration", false,
            List.of("towing-capacity","payload","tongue-weight")),
        new QuickRead("replacing-your-propane-tank", "propane-heading", "RV Propane",
            "Can You Go to Jail for Replacing Your Propane Tank?",
            "Can you swap an empty propane cylinder and replace the regulator right beside it? Here’s when to check state licensing rules for RV propane repairs.",
            "propane-behind-bars.png", "A puzzled camper clutching a DOT propane cylinder inside a jail cell", true,
            List.of("dot-propane-cylinder","asme-propane-tank")),
        new QuickRead("are-chocks-enough", "chocks-heading", "Campsite Setup",
            "Are Chocks Enough on a Hill?",
            "I park my travel trailer on a sloping street to load up for a trip. If I unhitch the truck to run an errand, what keeps the trailer from rolling downhill?",
            "rubber-wheel-chocks.png", "Rubber chocks snug against the front and back of one trailer tire", false,
            List.of("wheel-chocks","brake-controller","breakaway-cable")),
        new QuickRead("diy-rv-winterizing", "winterizing-heading", "RV Maintenance",
            "How Difficult is Winterizing for a DIYer?",
            "Before the first freeze, what do you need to know about your RV’s plumbing to decide whether to winterize it yourself?",
            "winterizing.png", "A travel trailer in a snowstorm among pine trees", false,
            List.of("winterize","rv-antifreeze"))
    );
    private static final List<QuickRead> PUBLISHED = ALL.stream().filter(QuickRead::published).toList();

    public static List<QuickRead> visible(boolean previews) {
        return previews ? ALL : PUBLISHED;
    }
}
