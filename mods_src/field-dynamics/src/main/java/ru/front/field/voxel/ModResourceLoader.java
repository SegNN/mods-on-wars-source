package ru.front.field.voxel;

import java.io.InputStream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

final class ModResourceLoader {
    static final Logger LOGGER = LoggerFactory.getLogger("FieldDynamics/Anatomy");
    private ModResourceLoader() {}
    static InputStream open(String path) {
        return ModResourceLoader.class.getResourceAsStream("/" + path);
    }
}
