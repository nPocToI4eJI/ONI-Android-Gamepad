using System;
using System.Diagnostics;
using System.Linq;
using System.Reflection;
using System.IO;
using HarmonyLib;

namespace OniAndroidGamepad {
    [HarmonyPatch]
    public static class Probe {
        static readonly Stopwatch Clock = Stopwatch.StartNew();
        static MethodInfo target, log;
        static long next;
        static int attempts;
        static bool done;
        const string Prefix = "[ONI-GAMEPAD] ";
        static void Log(string message) {
            try {
                if (log == null) log = AccessTools.TypeByName("UnityEngine.Debug")?.GetMethod("Log", new[] { typeof(object) });
                if (log != null) { log.Invoke(null, new object[] { Prefix + message }); return; }
            } catch {}
            Console.WriteLine(Prefix + message);
        }
        static bool Prepare() {
            var t = AccessTools.TypeByName("KInputManager");
            if (t != null) target = AccessTools.Method(t, "Update", Type.EmptyTypes);
            Log(target == null ? "No KInputManager.Update" : "Bridge 1.0.0 patch target found");
            return target != null;
        }
        static MethodBase TargetMethod() { return target; }

        static object Call(object obj, string method, Type result, string javaName, params object[] args) {
            var mi = obj.GetType().GetMethods(BindingFlags.Public | BindingFlags.Instance).First(m => {
                var p = m.GetParameters();
                return m.Name == method && m.IsGenericMethodDefinition && m.GetGenericArguments().Length == 1 && p.Length == 2 && p[0].ParameterType == typeof(string) && p[1].ParameterType == typeof(object[]);
            });
            return mi.MakeGenericMethod(result).Invoke(obj, new object[] { javaName, args });
        }
        static object Field(object obj, Type result, string name) {
            var mi = obj.GetType().GetMethods(BindingFlags.Public | BindingFlags.Instance).First(m => {
                var p = m.GetParameters();
                return m.Name == "GetStatic" && m.IsGenericMethodDefinition && m.GetGenericArguments().Length == 1 && p.Length == 1 && p[0].ParameterType == typeof(string);
            });
            return mi.MakeGenericMethod(result).Invoke(obj, new object[] { name });
        }
        static string Install() {
            var c = AccessTools.TypeByName("UnityEngine.AndroidJavaClass");
            var j = AccessTools.TypeByName("UnityEngine.AndroidJavaObject");
            if (c == null || j == null) throw new InvalidOperationException("Android JNI unavailable");
            byte[] data;
            using (var stream = typeof(Probe).Assembly.GetManifestResourceStream("OniAndroidGamepad.Bridge.dex")) {
                if (stream == null) throw new InvalidOperationException("Embedded bridge DEX missing");
                using (var ms = new MemoryStream()) { stream.CopyTo(ms); data = ms.ToArray(); }
            }
            var signed = new sbyte[data.Length];
            Buffer.BlockCopy(data, 0, signed, 0, data.Length);
            // Load only the embedded build artifact, in memory. No APK modifications or downloaded code.
            using (var player = (IDisposable)Activator.CreateInstance(c, new object[] { "com.unity3d.player.UnityPlayer" }))
            using (var activity = (IDisposable)Field(player, j, "currentActivity")) {
                if (activity == null) throw new InvalidOperationException("Unity currentActivity unavailable");
                using (var parent = (IDisposable)Call(activity, "Call", j, "getClassLoader"))
                using (var buffers = (IDisposable)Activator.CreateInstance(c, new object[] { "java.nio.ByteBuffer" }))
                using (var buffer = (IDisposable)Call(buffers, "CallStatic", j, "wrap", new object[] { signed }))
                using (var loader = (IDisposable)Activator.CreateInstance(j, new object[] { "dalvik.system.InMemoryDexClassLoader", new object[] { buffer, parent } }))
                using (var klass = (IDisposable)Call(loader, "Call", j, "loadClass", "oni.android.gamepad.Bridge"))
                using (var bridge = (IDisposable)Call(klass, "Call", j, "newInstance")) {
                    return (string)Call(bridge, "Call", typeof(string), "install");
                }
            }
        }
        static void Postfix() {
            if (done || Clock.ElapsedMilliseconds < next) return;
            try {
                Log(Install());
                done = true;
            } catch (Exception ex) {
                Log("Bridge loader attempt " + (++attempts) + ": " + ex.GetBaseException());
                next = Clock.ElapsedMilliseconds + 2000;
                if (attempts >= 3) { done = true; Log("Bridge disabled; original input unchanged."); }
            }
        }
    }
}
