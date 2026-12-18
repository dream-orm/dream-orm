package com.dream.tests.util;

import com.dream.util.common.ObjectMap;
import com.dream.util.common.ObjectWrapper;
import com.dream.util.exception.DreamRunTimeException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class ObjectWrapperTest {

    @AfterEach
    void clearWrapperCache() {
        ObjectWrapper.clear();
    }

    @Test
    void createsAndWritesAnObjectThroughItsPublicProperties() {
        ObjectWrapper wrapper = ObjectWrapper.wrapper(Profile.class);

        wrapper.set("name", "dream");
        wrapper.set("active", true);

        Profile profile = (Profile) wrapper.getObject();
        assertEquals("dream", profile.getName());
        assertTrue(profile.isActive());
        assertEquals("dream", wrapper.get("name"));
        assertTrue((Boolean) wrapper.get("active"));
    }

    @Test
    void readsAndWritesNestedBeanProperties() {
        Holder holder = new Holder();
        holder.setProfile(new Profile());
        ObjectWrapper wrapper = ObjectWrapper.wrapper(holder);

        wrapper.set("profile.name", "nested");

        assertEquals("nested", holder.getProfile().getName());
        assertEquals("nested", wrapper.get("profile.name"));
    }

    @Test
    void usesMapsForDynamicObjectsAndNestedAccess() {
        Map<String, Object> root = new HashMap<>();
        Profile profile = new Profile();
        profile.setName("before");
        root.put("profile", profile);
        ObjectWrapper wrapper = ObjectWrapper.wrapper(root);

        wrapper.set("title", "root");
        wrapper.set("profile.name", "after");

        assertEquals("root", wrapper.get("title"));
        assertEquals("after", wrapper.get("profile.name"));
        assertEquals("after", profile.getName());
        assertSame(root, wrapper.getObject());
    }

    @Test
    void accessesListAndArrayItemsByNumericProperty() {
        List<Profile> list = new ArrayList<>();
        Profile profile = new Profile();
        profile.setName("first");
        list.add(profile);

        ObjectWrapper listWrapper = ObjectWrapper.wrapper(list);
        assertSame(profile, listWrapper.get("0"));
        assertNull(listWrapper.get("1"));
        assertSame(list, listWrapper.get("name"));

        ObjectWrapper arrayWrapper = ObjectWrapper.wrapper(new String[]{"a", "b"});
        assertEquals("a", arrayWrapper.get("0"));
        assertEquals("b", arrayWrapper.get("1"));
        assertNull(arrayWrapper.get("2"));
    }

    @Test
    void objectMapChecksBuiltInsBeforeTheWrappedObject() {
        Profile profile = new Profile();
        profile.setName("from-profile");
        Map<String, Object> built = new HashMap<>();
        built.put("source", "map");
        ObjectMap objectMap = new ObjectMap(profile, built);

        assertEquals("map", objectMap.get("source"));
        assertEquals("from-profile", objectMap.get("name"));
        assertTrue(objectMap.containsKey("name"));
        assertEquals(
                "from-profile",
                objectMap.getOrDefault("name", "fallback")
        );
        assertFalse(objectMap.containsKey("missing"));
        assertEquals(
                "fallback",
                objectMap.getOrDefault("missing", "fallback")
        );
        assertEquals(1, objectMap.size());
        assertSame(objectMap.wrapper(), objectMap.wrapper());

        objectMap.put("name", "overridden");
        assertEquals("overridden", objectMap.get("name"));
    }

    @Test
    void reportsUnknownBeanPropertiesAndUnsupportedWrites() {
        ObjectWrapper bean = ObjectWrapper.wrapper(Profile.class);
        DreamRunTimeException missingGetter = assertThrows(
                DreamRunTimeException.class,
                () -> bean.get("missing")
        );
        assertTrue(missingGetter.getMessage().contains("getter方法"));

        DreamRunTimeException missingSetter = assertThrows(
                DreamRunTimeException.class,
                () -> bean.set("missing", "value")
        );
        assertTrue(missingSetter.getMessage().contains("setter方法"));

        RuntimeException arrayWrite = assertThrows(
                RuntimeException.class,
                () -> ObjectWrapper.wrapper(Arrays.asList("a")).set("0", "b")
        );
        assertEquals("UnsupportedOperationException", arrayWrite.getClass().getSimpleName());
    }

    @Test
    void removesAndClearsCachedFactories() {
        ObjectWrapper.wrapper(Profile.class);
        assertNotNull(ObjectWrapper.remove(Profile.class));
        assertNull(ObjectWrapper.remove(Profile.class));

        ObjectWrapper.wrapper(Profile.class);
        ObjectWrapper.clear();
        assertNull(ObjectWrapper.remove(Profile.class));
    }

    @Test
    void basicValuesCanBeReplacedThroughTheWrapper() {
        ObjectWrapper wrapper = ObjectWrapper.wrapper("before", false);

        assertEquals("before", wrapper.get("anything"));
        wrapper.set("anything", "after");
        assertEquals("after", wrapper.getObject());
    }

    public static class Holder {
        private Profile profile;

        public Profile getProfile() {
            return profile;
        }

        public void setProfile(Profile profile) {
            this.profile = profile;
        }
    }

    public static class Profile {
        private String name;
        private boolean active;

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public boolean isActive() {
            return active;
        }

        public void setActive(boolean active) {
            this.active = active;
        }
    }
}
