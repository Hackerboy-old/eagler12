#!/usr/bin/env python3
"""
Regenerates src/wasm-gc-teavm/js/teavm_runtime_upstream.js from the upstream TeaVM sources.

Usage: python3 build_teavm_runtime.py /path/to/konsoletyper-teavm-checkout
Requires: tsc (TypeScript) on PATH

Takes core/src/main/js/wasm-gc-runtime/runtime.ts, applies the small Eaglercraft patches
(load() also returns modules.classes / modules.deobfuscator and exports.debugInfo /
exports.deobfuscator / exports.memory), strips the ES module syntax, and compiles it to a
classic script that defines globalThis.TeaVM.wasmGC
"""
import os, re, subprocess, sys, tempfile

upstream = sys.argv[1]
out_file = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "src", "wasm-gc-teavm", "js", "teavm_runtime_upstream.js")
src = open(os.path.join(upstream, "core/src/main/js/wasm-gc-runtime/runtime.ts")).read()

def rep(old, new):
    global src
    if old not in src:
        sys.exit("patch target not found (upstream changed?): " + old[:60])
    src = src.replace(old, new, 1)

rep("""): Promise<WebAssembly.Instance | null> {
    if (typeof path !== "string" && !options.path) {""", """): Promise<{ instance: WebAssembly.Instance; module: WebAssembly.Module } | null> {
    if (typeof path !== "string" && !options.path) {""")
rep("""        defaultsResult.supplyExports(instance.exports);
        return instance;
    } catch (e) {
        console.warn("Could not load deobfuscator", e);""", """        defaultsResult.supplyExports(instance.exports);
        return { instance, module };
    } catch (e) {
        console.warn("Could not load deobfuscator", e);""")
rep("""        const deobfuscator = createDeobfuscator(moduleToPass, debugInfo, deobfuscatorFactory);
        if (deobfuscator !== null) {
            defaultsResult.supplyStackDeobfuscator(deobfuscator);
        }""", """        const deobfuscator = createDeobfuscator(moduleToPass, debugInfo, deobfuscatorFactory.instance);
        if (deobfuscator !== null) {
            defaultsResult.supplyStackDeobfuscator(deobfuscator);
            userExports["deobfuscator"] = deobfuscator;
        }""")
rep("""    const teavm: TeaVMInstance = {
        exports: userExports,
        instance,
        module,""", """    userExports["debugInfo"] = debugInfo;
    userExports["memory"] = (importObj["env"] as any)["memory"];
    const teavm: TeaVMInstance = {
        exports: userExports,
        instance,
        module,
        modules: {
            classes: module,
            deobfuscator: deobfuscatorFactory ? deobfuscatorFactory.module : null
        },""")
rep("""    module: WebAssembly.Module;
    killedWithCode: number | null;
}""", """    module: WebAssembly.Module;
    modules: { classes: WebAssembly.Module; deobfuscator: WebAssembly.Module | null };
    killedWithCode: number | null;
}""")

# Eaglercraft: finalization callbacks are queued and run when the game loop calls teavm.pollAsyncCallbacks
# (PlatformRuntime imports it) instead of running Java code from an arbitrary FinalizationRegistry callback
rep("""function coreImports(imports: Record<string, unknown>, context: Context): void {
""", """function coreImports(imports: Record<string, unknown>, context: Context): void {
    const asyncCallbackQueue: Array<() => void> = [];
""")
rep("""            (report as Function)(heldValue.queue, ref);""", """            asyncCallbackQueue.push(() => (report as Function)(heldValue.queue, ref));""")
rep("""            (report as Function)(heldValue);
        }
    });
    imports.teavm = {""", """            asyncCallbackQueue.push(() => (report as Function)(heldValue));
        }
    });
    imports.teavm = {
        pollAsyncCallbacks() {
            while (asyncCallbackQueue.length > 0) {
                const fn = asyncCallbackQueue.shift()!;
                if (context.killedWithCode === null) {
                    fn();
                }
            }
        },""")

# Eaglercraft: BetterJSStringConverter imports teavmJso.charAt, which upstream no longer provides
rep("""    imports.teavmJso = {
""", """    imports.teavmJso = {
        charAt: (s: string, index: number) => s.charCodeAt(index),
""")

# Eaglercraft: the entry point is run through WebAssembly.promising(main.__impl) and errors are
# translated with main.__rethrow, so exported functions expose both
rep(r"""        return new Function("rethrowJavaAsJs", "checkAlive", "fn",
            `return function(${paramsAsString}) {\n` +
            `    checkAlive();\n` +
            `    try {\n` +
            `        return fn(${params.join(', ')});\n` +
            `    } catch (e) {\n` +
            `        rethrowJavaAsJs(e);\n` +
            `    }\n` +
            `};`
        )(rethrowJavaAsJs, checkAliveFn, fn) as Function;
    }""", r"""        const wrapped = new Function("rethrowJavaAsJs", "checkAlive", "fn",
            `return function(${paramsAsString}) {\n` +
            `    checkAlive();\n` +
            `    try {\n` +
            `        return fn(${params.join(', ')});\n` +
            `    } catch (e) {\n` +
            `        rethrowJavaAsJs(e);\n` +
            `    }\n` +
            `};`
        )(rethrowJavaAsJs, checkAliveFn, fn) as Function;
        (wrapped as any)["__impl"] = fn;
        (wrapped as any)["__rethrow"] = rethrowJavaAsJs;
        return wrapped;
    }""")

src = re.sub(r"^export ", "", src, flags=re.M)
src = src.replace("import('node:fs/promises')", "Promise.resolve(null as any)")
src += '\n(globalThis as any)["TeaVM"] = (globalThis as any)["TeaVM"] || {};\n'
src += '(globalThis as any)["TeaVM"]["wasmGC"] = { load, defaults, wrapImport, ExitError };\n'
src = "declare const process: any;\n(function() {\n" + src + "\n})();\n"

with tempfile.TemporaryDirectory() as tmp:
    ts = os.path.join(tmp, "teavm_runtime_upstream.ts")
    open(ts, "w").write(src)
    subprocess.check_call(["tsc", ts, "--target", "ES2022", "--lib", "ES2022,DOM", "--skipLibCheck",
                           "--removeComments", "--outDir", os.path.join(tmp, "dist")])
    js = open(os.path.join(tmp, "dist", "teavm_runtime_upstream.js")).read()

header = """/*
 * TeaVM WASM GC runtime from upstream konsoletyper/teavm (runtime.ts compiled with tsc),
 * with Eaglercraft patches: load() also returns modules.classes / modules.deobfuscator and
 * exports.debugInfo / exports.deobfuscator / exports.memory.
 * This file is NOT run through the Closure compiler, it is prepended to eagruntime.js by CompileEagRuntimeJS.
 * Regenerate with: python3 wasm_gc_teavm/tools/build_teavm_runtime.py <teavm checkout>
 */
"""
open(out_file, "w").write(header + js)
print("wrote", os.path.normpath(out_file))
