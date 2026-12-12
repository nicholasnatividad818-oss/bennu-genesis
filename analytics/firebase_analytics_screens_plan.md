# Firebase Analytics screen view plan

All Screens

| TaskID | Completed | Title | Description | File Path |
| :----- | :-------- | :---- | :---------- | :-------- |
| 1 | [x] | Sign in | Email / Google / phone sign-in, shown until a user is signed in (state-based) | `app/src/main/java/com/example/ui/auth/AuthScreen.kt` |
| 2 | [x] | Blueprint | NavHost route `blueprint` (start destination) | `app/src/main/java/com/example/ui/screens/BlueprintScreen.kt` |
| 3 | [x] | Simulator | NavHost route `simulator` | `app/src/main/java/com/example/ui/screens/SimulatorScreen.kt` |
| 4 | [x] | Site Check | NavHost route `feasibility` | `app/src/main/java/com/example/ui/screens/FeasibilityScreen.kt` |
| 5 | [x] | Impact | NavHost route `impact` | `app/src/main/java/com/example/ui/screens/ImpactScreen.kt` |
| 6 | [x] | Account | NavHost route `account` | `app/src/main/java/com/example/ui/account/AccountScreen.kt` |
| 7 | [x] | Subsystem detail | Bottom sheet over the current screen, logged as `subsystem_detail` when opened | `app/src/main/java/com/example/ui/components/SharedComponents.kt` |

Implementation: `MainActivity.kt` — a `DisposableEffect` `OnDestinationChangedListener` on the NavHost (tasks 2–6), and `LaunchedEffect`s for the sign-in gate (task 1) and the subsystem sheet (task 7).
