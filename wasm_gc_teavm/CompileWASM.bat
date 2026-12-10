@echo off
title gradlew generateWasmGC
call gradlew generateWasmGC copyWasmGCRuntime
pause