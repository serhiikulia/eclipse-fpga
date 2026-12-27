# FPGA Tools for Eclipse

[![Eclipse FPGA build](https://github.com/serhiikulia/eclipse-fpga/actions/workflows/build.yml/badge.svg)](https://github.com/serhiikulia/eclipse-fpga/actions/workflows/build.yml)

Edit Verilog and SystemVerilog, simulate a design, inspect nextpnr results and build a bitstream from an Eclipse workspace. The first board template targets the Sipeed Tang Nano 9K. Existing Makefile projects can use other boards.

## Install

The initial test platform is Linux x86-64 with Eclipse Platform 4.42 and JDK 27. The plug-in uses Java 21 bytecode. Use a JDK supported by your Eclipse installation. Eclipse must provide the IDE, Console, LSP4E, TM4E, and Gson bundles.

1. Choose **Help → Install New Software → Add → Archive** and select the complete `fpga-tools-1.4.0.zip`.
2. Select **FPGA Development → FPGA Tools for Eclipse** and review dependencies and artifact provenance. Local development builds are unsigned. Restart Eclipse.
3. Install GNU Make, OSS CAD Suite and Verible separately. Set the tool directories in **Window → Preferences → FPGA** if they are outside PATH. Restart Eclipse after changing Verible.
4. Choose **Window → Perspective → Open Perspective → Other → FPGA**. The right pane contains FPGA Tasks & Reports and Outline. Project Explorer is on the left, with Console and Problems below the editor.

## First design

Use **File → New → Other → FPGA → FPGA Project (Tang Nano 9K)**. Enter a new directory name. Leave the external generator unchecked to use the bundled clock divider and testbench. Finish opens the FPGA perspective and `top.v`.

With a source file active, use **Lint**, **Simulate**, then **Waves**. The example builds a VCD with Icarus Verilog and opens GTKWave externally. **Build** runs Yosys, nextpnr-himbaechel and gowin_pack. Check `build/top.fs` and the report pane. Build and simulation work without a board.
Choose **FPGA → Simulate Testbench…** or the matching Tasks button to run `make sim TB=tb_clock` for `tb/tb_clock.v` or `tb/tb_clock.sv`. The list scans direct children of `tb/` with simple Verilog identifiers as basenames. Match the top module to the filename and use distinct names. Existing Makefiles must honor `TB` in the `sim` target. **Simulate** still runs `make sim`.

Only execute Makefiles and generators you trust. Check the displayed directory, board revision, device, pin assignments and voltage settings before programming. **Load SRAM** is temporary. **Flash** writes nonvolatile memory. The plug-in asks for confirmation before running each Make target. Wait for the console exit code before starting another build in the same directory.

## Existing workflows

- The wizard creates a normal Eclipse project with a `.project` file. The default parent is `~/Projects/FPGA`. An executable `~/.local/bin/fpga-new` is preselected when present. It receives one project name and must create `<parent>/<name>/top.v`. The bundled template works independently of this script and does not initialize Git.
- Open an existing file with Generic Editor. Make actions search upward from the active file for the closest `Makefile`. The task buttons use fixed targets. Adapt your Makefile to the table below. HDL parsing and formatting use Verible, while syntax colors use a small TextMate grammar.
- Add `--report build/report.json` to nextpnr for utilization and per-clock achieved and target MHz. Rebuild before reading the results. The panel shows the last saved report, including after a failed or skipped build. Combinational designs may have no clock data.
- **FPGA → Local Terminal** opens an interactive shell in the nearest Makefile directory, the active workspace project, or your home directory. Each invocation opens a new tab. Requires Eclipse Terminal with its Local connector. The configured tool directories are added to PATH before shell startup.
- **Detect** runs the project's board detection target in Console. UART opens an external kitty terminal with picocom. Set device and baud rate in Preferences. These optional tools must be on PATH.
- The bundled Makefile uses a single Verilog source. Adjust `SOURCES`, constraints and testbench for your design. SystemVerilog synthesis support depends on the selected Yosys frontend.

### Emacs scheme
In Generic Editor, Enter carries indentation forward and adds four spaces after common HDL block openers. **FPGA → Format HDL** runs `verible-verilog-format` on the entire editor buffer, including unsaved changes. Review the result and save normally. A formatter error leaves the buffer unchanged.

In Generic Editor, start typing a keyword or an identifier from the current document. Press **Alt+/** to invoke Content Assist with the Emacs key scheme. **Ctrl+Space** sets the mark. Choose a template to insert an indented block. Local proposals work independently of Verible.

Use **Ctrl+C, Shift+F, N** for the project wizard. For the following commands, press **Ctrl+C**, then **F**, then the listed key. Other schemes can use the FPGA menu.

| Key | Command |
| --- | --- |
| B | make all |
| L | make lint |
| S | make sim |
| W | make wave |
| F | Format HDL with Verible |
| D | make detect |
| P | make load |
| Shift+P | make flash |
| C | make clean |
| T | Local Terminal |
| U | UART |

## Build and test

Import the repository into Eclipse PDE as an existing project, or use a Linux Eclipse SDK with the dependencies above and p2 publisher applications. The command line build requires Bash, JDK 21 or later, Python 3 and unzip. Use a local file-based Eclipse installation and paths without spaces for the test scripts. Close the SDK before building to avoid p2 locks.

```sh
export ECLIPSE_HOME=/path/to/eclipse
./build.sh
./tests/smoke.sh
./tests/ui.sh
```

GitHub Actions builds the plug-in with JDK 21 and Eclipse CDT 2026-06, installs the generated p2 archive in the temporary IDE and runs the smoke test with OSS CAD Suite 2026-06-01. Download the **eclipse-fpga-p2** artifact from a successful run and extract the outer GitHub ZIP before installing the enclosed p2 ZIP.

The build stages a plug-in and feature and publishes an offline p2 archive under `build/`. The smoke test needs the command line FPGA tools on PATH. It exercises template creation, report parsing, Verilator, simulation and bitstream generation. The UI check launches a temporary graphical workbench, loads the packaged bundle, exercises the wizard and verifies the perspective, report view and editor. It requires a desktop session. Neither test programs hardware.

## License

Apache-2.0. See [LICENSE](LICENSE). Eclipse, Verible, OSS CAD Suite and terminal programs are separate dependencies distributed under their own licenses.

## Installation troubleshooting

If p2 reports a missing TM4E feature for an existing CDT installation, enable the matching Eclipse release repository and check the installed TM4E and TM4E Language Pack features. This ZIP only includes FPGA Tools. The UI test loads the extracted bundle directly, so it does not substitute for checking dependency resolution on the target distribution.

See [CONTRIBUTING.md](CONTRIBUTING.md) and [RELEASE.md](RELEASE.md) for development and release checks.
