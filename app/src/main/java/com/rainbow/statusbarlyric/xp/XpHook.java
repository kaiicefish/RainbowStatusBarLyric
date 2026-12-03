package com.rainbow.statusbarlyric.xp;

import java.lang.reflect.Executable;
import java.util.List;

import io.github.libxposed.api.XposedInterface;

/** 前后置回调，经 libxposed Chain 适配。 */
public abstract class XpHook implements XposedInterface.Hooker {

    protected void before(Param param) throws Throwable {
    }

    protected void after(Param param) throws Throwable {
    }

    @Override
    public final Object intercept(XposedInterface.Chain chain) throws Throwable {
        Param param = new Param(chain);
        before(param);
        if (param.resultSet) {
            after(param);
            return param.result;
        }
        Object ret;
        try {
            ret = chain.proceed(param.args);
        } catch (Throwable t) {
            param.throwable = t;
            after(param);
            if (param.throwable != null) {
                throw param.throwable;
            }
            return null;
        }
        param.result = ret;
        after(param);
        return param.result;
    }

    public static final class Param {
        public final Object[] args;
        public final Object thisObject;
        public final Executable method;
        Object result;
        boolean resultSet;
        Throwable throwable;

        Param(XposedInterface.Chain chain) {
            List<Object> list = chain.getArgs();
            this.args = list == null ? new Object[0] : list.toArray();
            this.thisObject = chain.getThisObject();
            this.method = chain.getExecutable();
        }

        public Object getResult() {
            return result;
        }

        public void setResult(Object value) {
            this.result = value;
            this.resultSet = true;
        }

        public Throwable getThrowable() {
            return throwable;
        }

        public Object getObjectField(String name) {
            return Xp.getObjectField(thisObject, name);
        }
    }
}