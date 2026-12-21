
# EaglercraftX WASM-GC Runtime

This folder contains the Gradle project for compiling the EaglercraftX client to WASM. It builds with the regular upstream release of [TeaVM](https://github.com/konsoletyper/teavm), which Gradle downloads from Maven Central automatically. The old Eaglercraft fork ([eagler-teavm, branch eagler-r3](https://github.com/Eaglercraft-TeaVM-Fork/eagler-teavm/tree/eagler-r3)) is no longer needed. The Eaglercraft specific runtime code lives in `../src/wasm-gc-teavm`.

### To update TeaVM:
Run `./UpdateTeaVM.sh` (Linux/macOS) or `UpdateTeaVM.bat` (Windows) from this folder. It looks up the newest TeaVM release on Maven Central, changes the version in `build.gradle`, and checks that Gradle can download it and that the game still compiles. If the check fails, the Gradle files are put back. Then run `./CompileWASMClient.sh` to do the full build, which is the real test.
- `./UpdateTeaVM.sh --dev` installs the newest development build, made from TeaVM's latest commits (published at teavm.org/maven/repository). It is newer than the releases but less stable
- `./UpdateTeaVM.sh --check` only shows the current and newest version (add `--dev` to see development builds)
- `./UpdateTeaVM.sh 0.17.0` switches to one specific version, so it also works as a rollback
- `./UpdateTeaVM.sh --no-verify` edits the Gradle files without the Gradle check

This only updates the WASM GC build. The JS build in the repository root stays on its own TeaVM version.

### To compile the client:
Run `./CompileWASMClient.sh` from this folder to execute the following steps in order:
1. `CompileEPK` compiles the assets.epk file
2. `CompileWASM` compiles the classes.wasm file
3. `CompileEagRuntimeJS` compiles the eagruntime.js file
4. `MakeWASMClientBundle` bundles the client into an EPW file

The final assets.epw and offline download will be in the "javascript_dist" folder

### Optional Steps:
- Run `CompileBootstrapJS` to recompile bootstrap.js in the javascript_dist folder
- Run `CompileLoaderWASM`to recompile loader.js and loader.wasm (requires emscripten)

### Potential issues when porting:
- Disabling VSync causes bad input lag, the solution to this problem is to remove the vsync option and force people to play with vsync enabled, like all other browser games
- TeaVM's WASM GC backend is still under development and will sometimes generate broken code with nested try/finally statements in a try/catch block, or other strange runtime glitches
- Fewer reflection features are supported in WASM GC than the JavaScript backend (so far)
- Do not use `@Async` or any sort of callback (like addEventListener) in your Java, you must implement async functions in JavaScript in `../src/wasm-gc-teavm/js`, using JSPI to suspend/resume the thread for promises, or by pushing events into a queue that you can poll from your Java for event handlers.
- Functions imported via the `@Import` will not catch exceptions, if you want proper exception handling you must call the imported function through the JSO
