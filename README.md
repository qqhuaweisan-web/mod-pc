# PC Builder

Minecraft Java 1.21.1 mod for NeoForge (Java 21).

## Direction

This project is a **Minecraft PC-building mod**, not a PC-building simulator.
The goal is to let players collect individual parts, install compatible components
into a PC case, connect peripherals, power on the computer, and use its in-game
functions.

## Planned catalog

- Core PC parts: cases, motherboards, Intel/AMD CPUs, NVIDIA/AMD GPUs, RAM,
  SSD/HDD storage, power supplies, air/liquid cooling and case fans.
- Displays: basic, gaming and high-refresh-rate monitors.
- Input devices: keyboards and mice, with different tiers and styles.
- Later expansion: speakers, headsets, microphones, webcams, controllers and cables.

The initial catalog data lives in `src/main/resources/data/modpc/pc_catalog.json`.
It is a starting catalogue, not a claim that every real-world product model is
already implemented.

## Gameplay milestones

1. Register the part and peripheral items.
2. Add a PC case menu with dedicated slots for each component category.
3. Validate socket, memory generation, form factor, power and storage interfaces.
4. Persist installed parts when the block is saved/reloaded.
5. Add a power-on state and in-game computer screen/apps.
6. Expand the catalogue through data files rather than hard-coding every model.

Storage capacities (including 1 MB, 1 TB, 4 TB and larger) are in-game item
properties; they do not represent actual computer storage or change the player's
real device.

## Build

Use Java 21 and run `./gradlew build`. GitHub Actions builds the mod JAR.

## Hardware compatibility

The creative tab includes matched platform variants:

- Intel LGA1851 motherboard + Intel LGA1851 CPU + DDR5 RAM.
- AMD AM5 motherboard + AMD AM5 CPU + DDR5 RAM.
- AMD AM4 motherboard + AMD AM4 CPU + DDR4 RAM.

The assembly rejects a CPU whose socket does not match the installed board and
rejects DDR4/DDR5 memory that does not match the board's memory generation.
Generic legacy parts remain available as a compatibility fallback.
- The case has separate powered/unpowered visual model states; its front
  accent changes to a bright indicator when the PC starts and returns when
  it shuts down.
- GPU power checks use PSU wattage: RTX 5090 requires at least 1000 W,
  high-end Radeon requires 850 W, and the generic GPU requires 750 W.

## Current assembly controls

The PC case now uses hit-targeted mounting zones rather than accepting every part
from any face:

- Sneak + right-click the empty case to show the in-game placement guide.
- Install components by right-clicking the matching zone on the top face.
- Connect power/storage cables on the rear face, front-panel headers on the
  front face, and fan/RGB cables on the top face.
- A cable can only occupy its matching connector zone. A used connector,
  incompatible cable, missing prerequisite part, or powered-on case rejects
  the operation without consuming the held item. To unplug a cable, click its
  port again while holding that same cable; it is returned to the player's hand.
- To remove an installed component, click its mounting zone while holding
  the exact same component variant. The installed part is returned to the
  inventory; the held item is not consumed.
- Right-click the case with an empty hand to toggle power. The boot check
  requires the motherboard, CPU, RAM, PSU, a CPU cooling solution, thermal
  paste, ATX power, EPS power, and the front-panel power-button lead. GPU and
  SATA leads are required only when those parts are installed.
- A CPU water block can replace the air cooler, but then the custom loop must
  also contain a radiator, pump, reservoir, tubing and fittings. A GPU water
  block requires the same complete loop. The pump/cooler/fan circuit also
  needs the PWM lead.

- Cooling inventory includes tower air coolers, 240 mm and 360 mm AIO
  liquid coolers, plus 120 mm and 140 mm case fans.
- RTX 5090 specifically requires a 12V-2x6 GPU power cable; PCIe 8-pin is
  rejected for that card.
- GPU choices include RTX 4060, 4070 SUPER, 4080 SUPER, 5090, Radeon RX
  7800 XT and RX 7900 XTX. PSU choices include 550 W, 650 W, 750 W, 850 W,
  1000 W and 1600 W. The compatibility checker validates the required PSU
  wattage before accepting a GPU.
- Four separate DIMM slots accept up to four RAM sticks. The board checks
  DDR4/DDR5 compatibility in every slot, and additional sticks contribute to
  the in-game build score.
- Storage now includes SATA SSD, NVMe M.2 SSD and 3.5-inch HDD. NVMe uses
  the top-side M.2 mounting zone and does not need SATA cables; SATA SSD and
  HDD use separate side-panel bays. Each SATA drive needs its own power and
  data cable connection.
- Up to three case fans can be installed in separate front-panel zones (left,
  centre and right). PWM leads use three independent headers, and ARGB uses two
  independent headers. The boot check counts cooling devices and requires
  enough PWM leads.
- Older saved cases migrate their previously connected cables to the new
  connector-port layout when loaded.

The current hit zones are functional interaction regions on the chassis block;
they are not yet a rendered 3D motherboard or visible flexible cable model.
Dynamic interior rendering, a full inventory screen, hardware-specific model
variants, and the virtual desktop remain future milestones.
