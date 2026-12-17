package com.example.naviniti

data class FloorInfo(
    val floorName: String,
    val rooms:     List<String>
)

data class BuildingInfo(
    val name:        String,
    val floors:      List<FloorInfo>,
    val description: String = ""
)

val buildingInfoMap: Map<String, BuildingInfo> = mapOf(

    "Kalam Hostel" to BuildingInfo(
        name   = "Kalam Hostel",
        floors = listOf(
            FloorInfo("Ground Floor", listOf("Barber"))
        )
    ),

    "Central Workshop" to BuildingInfo(
        name   = "Central Workshop",
        floors = listOf(
            FloorInfo("Ground Floor", listOf(
                "Incharge Room",
                "Precision Manufacturing & Measurement Centre",
                "Quality Inspection and Product Validation Lab",
                "Computerised Hydraulic Base",
                "Hydraulic Press",
                "Laser Engraver",
                "Stir Casting Machine",
                "Drilling and Tapping",
                "Fitting",
                "Welding"
            ))
        )
    ),

    "Department of Mechanical" to BuildingInfo(
        name   = "Department of Mechanical",
        floors = listOf(
            FloorInfo("Ground Floor", listOf(
                "Thermal and Fluids Lab",
                "Material Processing and Tech Lab",
                "Design and Dynamics Lab"
            )),
            FloorInfo("1st Floor", listOf(
                "HOD Cabin",
                "Department Office",
                "Faculty Cabin of Mechanical",
                "Robotics Lab",
                "DREAAMS Lab"
            ))
        )
    ),

    "Department of ECE" to BuildingInfo(
        name   = "Department of ECE",
        floors = listOf(
            FloorInfo("Ground Floor", listOf(
                "DSP Lab",
                "Electrical Drives and Instrumentation Lab",
                "Drones Lab",
                "Embedded Systems and IOT Lab",
                "Microprocessor and Microcontroller Lab",
                "VLSI and DSP Lab"
            )),
            FloorInfo("1st Floor", listOf(
                "Computational Lab",
                "High Performance Computing and Research"
            )),
            FloorInfo("2nd Floor", listOf(
                "Artificial Intelligence and Data Science Lab",
                "Cyber Physical System Lab"
            )),
            FloorInfo("3rd Floor", listOf(
                "QF and Simulation Lab",
                "Antennas Lab",
                "Communications Lab",
                "5G Lab"
            ))
        )
    ),

    "Department of CSE" to BuildingInfo(
        name   = "Department of CSE",
        floors = listOf(
            FloorInfo("Ground Floor", listOf("Project Room")),
            FloorInfo("1st Floor",    listOf("Computing Lab")),
            FloorInfo("2nd Floor",    listOf("Software Design and Product Level")),
            FloorInfo("3rd Floor",    listOf("Analog Circuits Lab"))
        )
    ),

    "CSE Department" to BuildingInfo(
        name   = "CSE Department",
        floors = listOf(
            FloorInfo("Ground Floor", listOf("CSE Faculty Cabin")),
            FloorInfo("1st Floor",    listOf("CS101", "CS102")),
            FloorInfo("2nd Floor",    listOf("CS201", "CS202"))
        )
    ),

    "ECE Department" to BuildingInfo(
        name   = "ECE Department",
        floors = listOf(
            FloorInfo("Ground Floor", listOf("ECE Faculty Cabin")),
            FloorInfo("1st Floor",    listOf("EC101", "ME101")),
            FloorInfo("2nd Floor",    listOf("EC201", "ME201"))
        )
    ),

    "DOS" to BuildingInfo(
        name   = "DOS",
        floors = listOf(
            FloorInfo("1st Floor", listOf(
                "Surveillance Room",
                "Computer Centre",
                "Dr Nagaraju",
                "Staff Room"
            ))
        )
    ),

    "Dining Hall" to BuildingInfo(
        name   = "Dining Hall",
        floors = listOf(
            FloorInfo("Ground Floor", listOf(
                "Veg Section",
                "Girls Section"
            )),
            FloorInfo("1st Floor", listOf(
                "1st Year",
                "Non-Veg Section"
            ))
        )
    ),

    "IIITDM Kurnool" to BuildingInfo(
        name   = "IIITDM Kurnool",
        floors = listOf(
            FloorInfo("Ground Floor", listOf(
                "Drones PMU Lab"
            )),
            FloorInfo("1st Floor", listOf(
                "Store Room (LG-01)",
                "Director Cabin (LG-03)",
                "Conference Room (LG-02)"
            )),
            FloorInfo("2nd Floor", listOf(
                "Mini Conference Room (G01)",
                "Internal Audit Office (G02)",
                "Register / PA to Register (G03)"
            )),
            FloorInfo("3rd Floor", listOf(
                "Pantry (104)",
                "Training and Placement Office (101)",
                "Engineering and Maintenance (102)"
            ))
        )
    ),

    "Seminar Hall Complex" to BuildingInfo(
        name   = "Seminar Hall Complex",
        floors = listOf(
            FloorInfo("Ground Floor", listOf("Cafe")),
            FloorInfo("1st Floor", listOf(
                "Hundri Seminar Hall",
                "Krishna Seminar Hall"
            )),
            FloorInfo("2nd Floor", listOf("Tungabhadra Seminar Hall")),
            FloorInfo("3rd Floor", listOf("Seminar Hall Complex"))
        )
    ),

    "Administrative Building" to BuildingInfo(
        name   = "Administrative Building",
        floors = listOf(
            FloorInfo("Ground Floor", listOf(
                "SIC Lab"
            )),
            FloorInfo("1st Floor", listOf(
                "All Associate Deans (LG-07, LG-04)",
                "Dining Room (LG-05)",
                "Chairman (LG-06)"
            )),
            FloorInfo("2nd Floor", listOf(
                "Purchase Section (G04)",
                "Accounts Section (G05)",
                "Administration Section (G06)",
                "Academics Section (G07)"
            )),
            FloorInfo("3rd Floor", listOf(
                "Store Room (105)",
                "Communications",
                "Examination Room (108)",
                "Records Room (107)"
            ))
        )
    ),

    "DOS Faculty Cabins" to BuildingInfo(
        name   = "DOS Faculty Cabins",
        floors = listOf(
            FloorInfo("All Floors", listOf("Info coming soon"))
        )
    ),

    "DOS Class Rooms" to BuildingInfo(
        name   = "DOS Class Rooms",
        floors = listOf(
            FloorInfo("1st Floor", listOf(
                "DOS Seminar Hall",
                "SBI ATM",
                "DS102 (Sec B)",
                "DS101 (Sec A)"
            ))
        )
    ),

    "DOS Labs & Class Rooms" to BuildingInfo(
        name   = "DOS Labs & Class Rooms",
        floors = listOf(
            FloorInfo("Ground Floor", listOf(
                "DS103",
                "DS104",
                "DS105",
                "DS106",
                "DS107",
                "DS108",
                "HOD (DOS)",
                "Functional Nanomaterials Lab"
            )),
            FloorInfo("1st Floor", listOf(
                "IOT/CSE Lab",
                "VLSI Lab",
                "Maths Scholars Lab",
                "Language Lab",
                "Physics Lab"
            ))
        )
    )
)

// ── Buildings that get the special building icon ──
val buildingPlaceNames = setOf(
    "DOS",
    "Dining Hall",
    "IIITDM Kurnool",
    "Seminar Hall Complex",
    "Administrative Building",
    "CSE Department",
    "ECE Department",
    "Department of CSE",
    "Department of Mechanical",
    "Department of ECE",
    "Central Workshop",
    "DOS Class Rooms",
    "DOS Labs & Class Rooms",
    "Kalam Hostel",
    "DOS Faculty Cabins"
)