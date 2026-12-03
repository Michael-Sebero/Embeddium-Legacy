package org.embeddedt.embeddium.impl.render;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.reflect.Method;

public class ShaderModBridge {
    private static final MethodHandle SHADERS_ENABLED;
    private static final MethodHandle SHADERS_OPEN_SCREEN;
    /** May be null even when a shader mod is present (older API revisions); see {@link #isRenderingShadowPass()}. */
    private static final MethodHandle SHADOW_PASS;
    private static final MethodHandle NVIDIUM_ENABLED;

    static {
        MethodHandle shadersEnabled = null, shaderOpenScreen = null, shadowPass = null;
        try {
            Class<?> irisApiClass = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
            Method instanceGetter = irisApiClass.getDeclaredMethod("getInstance");
            Object irisApiInstance = instanceGetter.invoke(null);
            shadersEnabled = MethodHandles.lookup().unreflect(irisApiClass.getDeclaredMethod("isShaderPackInUse")).bindTo(irisApiInstance);
            shaderOpenScreen =  MethodHandles.lookup().unreflect(irisApiClass.getDeclaredMethod("openMainIrisScreenObj", Object.class)).bindTo(irisApiInstance);
            try {
                shadowPass = MethodHandles.lookup().unreflect(irisApiClass.getDeclaredMethod("isRenderingShadowPass")).bindTo(irisApiInstance);
            } catch (ReflectiveOperationException ignored) {
                // Handled in isRenderingShadowPass(): a shader mod we cannot ask is assumed to be mid-shadow-pass.
            }
        } catch (NoSuchMethodException e) {
            e.printStackTrace();
        } catch (Throwable ignored) {
        }
        SHADERS_ENABLED = shadersEnabled;
        SHADERS_OPEN_SCREEN = shaderOpenScreen;
        SHADOW_PASS = shadowPass;
        MethodHandle nvidiumEnabled = null;
        try {
            Class<?> nvidiumClass = Class.forName("me.cortex.nvidium.Nvidium");
            nvidiumEnabled = MethodHandles.lookup().findStaticGetter(nvidiumClass, "IS_ENABLED", boolean.class);
        } catch (Throwable ignored) {
        }
        NVIDIUM_ENABLED = nvidiumEnabled;
    }

    public static boolean isNvidiumEnabled() {
        if(NVIDIUM_ENABLED != null) {
            try {
                return (boolean)NVIDIUM_ENABLED.invokeExact();
            } catch(Throwable e) {
                return false;
            }
        } else {
            return false;
        }
    }

    public static boolean areShadersEnabled() {
        if(SHADERS_ENABLED != null) {
            try {
                return (boolean)SHADERS_ENABLED.invokeExact();
            } catch (Throwable e) {
                return false;
            }
        } else {
            return false;
        }
    }

    /**
     * @return {@code false} if no shader mod is installed; otherwise whether it reports being in its shadow pass.
     * A shader mod that is installed but cannot be queried is assumed to be in the shadow pass, so camera-based
     * optimizations stay off rather than corrupting its shadow map.
     */
    public static boolean isRenderingShadowPass() {
        if (SHADERS_ENABLED == null) {
            return false;
        }
        if (SHADOW_PASS == null) {
            return true;
        }
        try {
            return (boolean)SHADOW_PASS.invokeExact();
        } catch (Throwable e) {
            return true;
        }
    }

    public static boolean isShaderModPresent() {
        return SHADERS_ENABLED != null;
    }

    public static Object openShaderScreen(Object parentScreen) {
        if(SHADERS_OPEN_SCREEN != null) {
            try {
                return SHADERS_OPEN_SCREEN.invoke(parentScreen);
            } catch(Throwable e) {
                e.printStackTrace();
            }
        }
        return null;
    }
}
