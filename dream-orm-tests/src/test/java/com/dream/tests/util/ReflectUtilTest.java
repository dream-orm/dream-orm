package com.dream.tests.util;

import com.dream.util.exception.DreamRunTimeException;
import com.dream.util.reflect.ReflectUtil;
import org.junit.jupiter.api.Test;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ReflectUtilTest {

    @Test
    void createsPublicAndPrivateNoArgumentTypes() {
        PublicType publicType = ReflectUtil.create(PublicType.class);
        PrivateType privateType = ReflectUtil.create(PrivateType.class);

        assertNotNull(publicType);
        assertNotNull(privateType);
        DreamRunTimeException exception = assertThrows(
                DreamRunTimeException.class,
                () -> ReflectUtil.create(null)
        );
        assertEquals("创建实例失败：type不能为null", exception.getMessage());
    }

    @Test
    void reportsMissingConstructorsWithTheTypeName() {
        DreamRunTimeException exception = assertThrows(
                DreamRunTimeException.class,
                () -> ReflectUtil.create(NoDefaultConstructor.class)
        );

        assertTrue(exception.getMessage().contains(NoDefaultConstructor.class.getName()));
    }

    @Test
    void findsFieldsAndMethodsAcrossParentsAndInterfaces() {
        List<Field> fields = ReflectUtil.findField(Child.class);
        List<Method> methods = ReflectUtil.findMethod(Child.class);

        assertTrue(fields.stream().anyMatch(field -> "childValue".equals(field.getName())));
        assertTrue(fields.stream().anyMatch(field -> "parentValue".equals(field.getName())));
        assertTrue(methods.stream().anyMatch(method -> "childMethod".equals(method.getName())));
        assertTrue(methods.stream().anyMatch(method -> "fromContract".equals(method.getName())));
        assertNull(ReflectUtil.findField(null));
    }

    @Test
    void castsPrimitiveTypesToTheirWrappers() {
        assertSame(Byte.class, ReflectUtil.castClass(byte.class));
        assertSame(Short.class, ReflectUtil.castClass(short.class));
        assertSame(Integer.class, ReflectUtil.castClass(int.class));
        assertSame(Long.class, ReflectUtil.castClass(long.class));
        assertSame(Float.class, ReflectUtil.castClass(float.class));
        assertSame(Double.class, ReflectUtil.castClass(double.class));
        assertSame(Character.class, ReflectUtil.castClass(char.class));
        assertSame(Boolean.class, ReflectUtil.castClass(boolean.class));
        assertSame(String.class, ReflectUtil.castClass(String.class));
    }

    @Test
    void recognizesSupportedBaseTypes() {
        assertTrue(ReflectUtil.isBaseClass(int.class));
        assertTrue(ReflectUtil.isBaseClass(String.class));
        assertTrue(ReflectUtil.isBaseClass(java.sql.Date.class));
        assertFalse(ReflectUtil.isBaseClass(List.class));
        assertFalse(ReflectUtil.isBaseClass(Object[].class));
    }

    @Test
    void inspectsCollectionAndElementTypesFromMethodsAndFields() throws Exception {
        Method valuesMethod = TypedBean.class.getDeclaredMethod("getValues");
        Field namesField = TypedBean.class.getDeclaredField("names");

        assertSame(List.class, ReflectUtil.getRowType(TypedBean.class, valuesMethod));
        assertSame(String.class, ReflectUtil.getColType(TypedBean.class, valuesMethod));
        assertSame(List.class, ReflectUtil.getRowType(TypedBean.class, namesField));
        assertSame(String.class, ReflectUtil.getColType(TypedBean.class, namesField));
        assertSame(List.class, ReflectUtil.getRowType(String.class, valuesMethod));
        assertSame(String.class, ReflectUtil.getColType(TypedBean.class, TypedBean.class.getDeclaredMethod("getName")));
    }

    @Test
    void resolvesGenericVariablesInConcreteChildren() throws Exception {
        Method inherited = GenericParent.class.getDeclaredMethod("getValue");
        Field inheritedField = GenericParent.class.getDeclaredField("value");

        assertSame(String.class, ReflectUtil.getColType(StringChild.class, inherited));
        assertSame(String.class, ReflectUtil.getColType(StringChild.class, inheritedField));
    }

    @Test
    void loadsClassesAndWrapsClassNotFoundErrors() {
        assertSame(String.class, ReflectUtil.loadClass("java.lang.String"));
        assertSame(String.class, ReflectUtil.loadClass("java.lang.String", getClass().getClassLoader()));
        DreamRunTimeException exception = assertThrows(
                DreamRunTimeException.class,
                () -> ReflectUtil.loadClass("com.dream.DoesNotExist", getClass().getClassLoader())
        );
        assertTrue(exception.getMessage().contains("com.dream.DoesNotExist"));
    }

    @Test
    void readsEveryAttributeOfAnAnnotation() {
        Map<String, Object> values = ReflectUtil.getAnnotationMap(
                AnnotatedClass.class.getAnnotation(Marker.class)
        );

        assertEquals("sample", values.get("name"));
        assertEquals(3, values.get("count"));
        assertTrue((Boolean) values.get("enabled"));
        DreamRunTimeException exception = assertThrows(
                DreamRunTimeException.class,
                () -> ReflectUtil.getAnnotationMap(null)
        );
        assertEquals("读取注解失败：annotation不能为null", exception.getMessage());
    }

    interface Contract {
        void fromContract();
    }

    @Retention(RetentionPolicy.RUNTIME)
    public @interface Marker {
        String name();

        int count();

        boolean enabled();
    }

    public static class PublicType {
    }

    private static class PrivateType {
        private PrivateType() {
        }
    }

    public static class NoDefaultConstructor {
        public NoDefaultConstructor(String value) {
        }
    }

    static class Parent implements Contract {
        private int parentValue;

        @Override
        public void fromContract() {
        }
    }

    static class Child extends Parent {
        private int childValue;

        public void childMethod() {
        }
    }

    public static class TypedBean {
        private List<String> names;

        public List<String> getValues() {
            return null;
        }

        public String getName() {
            return null;
        }
    }

    public static class GenericParent<T> {
        private T value;

        public T getValue() {
            return value;
        }
    }

    public static class StringChild extends GenericParent<String> {
    }

    @Marker(name = "sample", count = 3, enabled = true)
    static class AnnotatedClass {
    }
}
