# Controller compatibility checklist

Use this checklist when testing a controller or a different OxyDroid version.

- [ ] Connect the controller and verify buttons, sticks, triggers and D-pad in the built-in controller test.
- [ ] Verify camera movement, cursor movement, mouse clicks, zoom and area selection.
- [ ] Check short and long View presses, radial menus, chord cancellation and ordinary button actions.
- [ ] Verify custom bindings, precision mode, secondary layer and profile persistence.
- [ ] Check settings navigation and JSON import/export.
- [ ] Check input release after disconnecting the controller or switching apps.
- [ ] Disable the mod, restart the game and verify original input behavior is restored.

For compatibility reports, include the OxyDroid version, game build, controller model, input mode and relevant steps to reproduce the issue. Share only relevant ONI-GAMEPAD log lines and remove personal information.

Automated tests cover profile parsing, input regions and radial sector selection. Real-device testing is required for Android input routing and game interaction.
