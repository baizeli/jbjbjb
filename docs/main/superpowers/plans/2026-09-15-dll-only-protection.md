# DLL-only Protection Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task.

**Goal:** Remove Linux SO/WSL compatibility from the protection pipeline and retain verified Windows x86-64 DLL support only.

**Architecture:** The protection descriptor and runtime platform model will contain only the Windows bootstrap DLL. Build tasks will compile and verify one native artifact locally, while Linux/WSL builders, scripts, and acceptance gates are removed.

**Tech Stack:** Java 17/21, Gradle, PowerShell, CMake/Ninja, Windows x86-64, Forge client.

**Spec:** Design approved in chat on 2026-09-15.

## Global Constraints

- Protected releases must contain `genesis_bootstrap.dll` and must not contain `libgenesis_bootstrap.so`.
- Linux and WSL are unsupported for protected runtime and native builds.
- Production validation uses `D:\mc\.minecraft` without deleting or resetting user data.

### Task 1: Runtime descriptor and verifier

Modify `ProtectionPlatform`, `ProtectionManifest`, descriptor protocol constants, verifier, and focused tests to remove Linux fields and require only the Windows DLL; bump the protocol version so old dual-platform descriptors are rejected.

### Task 2: Windows-only build pipeline

Modify `NativeBuildSupport`, protected Gradle tasks, `build.gradle`, and release scripts to build/verify one DLL and remove Linux builder parameters and loops.

### Task 3: Remove Linux/WSL native assets

Delete the WSL setup/build scripts and remove Linux branches from CMake and native build documentation/tests.

### Task 4: Verification

Run focused protection tests, full Gradle tests, DLL-only artifact checks, then launch the production Forge client from `D:\mc\.minecraft` and record results without mutating saves/configuration.
