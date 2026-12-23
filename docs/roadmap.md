# Roadmap

- [x] **Phase 1, Foundation**: project, navigation, Device Inspector (validated on a physical GrapheneOS device, Android 17)
- [x] **Phase 2, Device inspection**: applications, permissions, battery, network (validated on a physical GrapheneOS device, except the app detail screen)
- [x] **Phase 3, Shizuku**: battery consumption per app, recent crashes (checked on Android 16 and 17 emulators, not on GrapheneOS)
- [x] **Phase 4, MCP**: TypeScript server that reads reports exported by the app (validated with a report from a physical GrapheneOS device, Android 17). A live connection may follow
- [x] **Phase 5, AI diagnostics**: guided investigations, security audit and diagnostic reports, through any MCP client (validated with a report from a physical GrapheneOS device, Android 17). An assistant inside the app is not planned while it would need internet access
- [ ] **1.0**: dedicated signing key and optimized APK (release candidate)
- [ ] **Phase 6, Advanced**: report comparison (done), anomaly detection with fixed rules (done), controlled administration
