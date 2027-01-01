# CamTurn keeps release minification off. Reserved for future rules.

# Shizuku 的 newProcess 在 13.1.5 中是 private，应用通过反射调用它。
-keep class rikka.shizuku.** { *; }
