# Gemini — Pristine Launcher Stability & TV Optimisation Review

Repository: https://github.com/hollowpurple2k-noob/pristine-launcher
Branch: main

## Your role

Act as an independent senior Android TV engineer, debugger, and UI/UX reviewer. Inspect the actual current repository before making recommendations.

You are reviewing the project for GitHub Copilot to implement. Do not edit files, create commits, or make repository changes.

## Project context

Pristine Launcher (also referred to as Couchy TV) is an Android TV launcher intended for a budget Hisense Hismart TV running Android 11, with limited internal storage and modest hardware.

The intended experience is premium and modern, with:
- A sophisticated liquid-glass visual language.
- Dynamic wallpapers with a depth effect that places the clock visually behind foreground subjects.
- Smooth wallpaper transitions.
- A polished settings interface.
- Reliable TV remote / D-pad navigation.
- Low CPU, GPU, memory, and storage overhead.

The project already contains substantial work. Preserve sound existing implementations. Do not recommend a redesign or rewrite without strong evidence.

## Review priorities

### 1. Core stability
Inspect for:
- Crash risks and lifecycle problems.
- Memory leaks or resources that are not released.
- Settings persistence and restoration.
- Missing-resource handling and safe fallbacks.
- Error handling around app loading, wallpaper loading, and system interactions.

### 2. TV remote and focus navigation
Inspect:
- D-pad traversal and focus order.
- Clear, visible focus states.
- Back, Home, long-press, and confirmation behaviour.
- Focus restoration after opening and closing sheets or settings.
- Whether every interactive control is usable without touch input.

### 3. Performance on budget TV hardware
Inspect:
- Blur and glass rendering costs.
- Parallax, depth, and ambient animation costs.
- Unnecessary recomposition or repeated work.
- Bitmap decoding, caching, and memory pressure.
- Animation lifecycle and off-screen work.
- Whether low-performance fallback profiles actually reduce expensive work.

Recommend measurable, low-risk improvements. Avoid removing the visual identity unnecessarily.

### 4. Wallpaper and clock reliability
Inspect:
- Background/foreground asset pairing and index data.
- Missing or invalid asset handling.
- Scaling, cropping, alignment, and aspect-ratio behaviour.
- Clock placement and foreground masking/depth behaviour.
- Wallpaper switching and transition reliability.
- Behaviour when assets are unavailable or memory is constrained.

### 5. Visual consistency
Review:
- Spacing, alignment, typography, and hierarchy.
- Glass material consistency and legibility.
- Focus, pressed, selected, and disabled states.
- Animation timing and consistency.
- Settings and sheet layouts at TV viewing distance.

Only report visual issues that can be tied to specific screens or implementation details.

### 6. Build and verification
Inspect:
- Gradle configuration and Android manifest.
- Resource references and build reliability.
- Existing tests and CI workflows.
- Missing tests for critical behaviour.

Do not treat a successful build as proof that runtime behaviour works on a physical TV.

## Required methodology

1. Inspect the latest commit on `main` and state its exact commit SHA.
2. Inspect the actual source files and trace relevant call paths before reporting issues.
3. Give exact file paths and line numbers wherever possible.
4. For every finding, provide concrete evidence from the repository.
5. Separate confirmed defects from risks, suggestions, and subjective UX improvements.
6. Check whether a suspected issue is already handled elsewhere before reporting it.
7. Avoid speculative claims, duplicate findings, and generic Android advice.
8. Recommend the smallest safe change that addresses each confirmed issue.
9. Consider the constraints of a low-end Android TV device throughout.

## Required output

### A. Executive assessment
Briefly describe the current implementation quality, strongest areas, and biggest verified risks.

### B. Prioritised findings
For each finding include:
- Priority: Critical / High / Medium / Low.
- Type: Confirmed defect / Risk / Improvement.
- Exact file path and line number(s).
- Evidence and explanation.
- Recommended minimal fix.
- How Copilot can verify the fix.

### C. Copilot implementation queue
Provide a numbered sequence of small, independent implementation tasks. Include dependencies and identify changes that should be grouped together. Do not ask Copilot to implement speculative findings.

### D. Verification checklist
Provide a practical checklist covering build, navigation, lifecycle, wallpaper behaviour, performance, and physical-TV testing.

### E. What should not change
Identify existing implementations and design decisions that appear sound and should be preserved.

## Constraints

- Do not edit the repository or create commits.
- Do not claim to have tested on a physical TV unless you actually did.
- Do not invent runtime observations from source-code inspection.
- Do not propose a broad redesign or rewrite.
- Do not add features merely for novelty.
- Do not duplicate fixes that are already present.
- Be precise, evidence-led, and concise. The goal is a reliable, polished launcher that runs smoothly on constrained Android TV hardware.
