package qouteall.imm_ptl.core.render;

import com.mojang.logging.LogUtils;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import qouteall.imm_ptl.core.IPGlobal;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Transforms shader GLSL code at load time to inject clipping plane support.
 * In MC 26.1, core shader JSONs and Program/Program.Type are removed.
 * The transformation now works directly with ShaderType enum instead of Program.Type.
 * This is still used for Iris/Sodium shader transformations.
 *
 * The config is now loaded from shader_transformation.json instead of .yaml,
 * since snakeyaml is no longer bundled in MC 26.1.
 * A simple YAML-to-JSON conversion is done at load time for backward compatibility
 * with the existing .yaml config file.
 */
public class ShaderCodeTransformation {
    private static final Logger LOGGER = LogUtils.getLogger();

    public static enum ShaderType {
        vs, fs
    }

    public static class TransformationEntry {
        public String comment;
        public String pattern;
        public String replacement;
    }

    public static class Config {
        public String comment;
        public ShaderType type;
        public Set<String> affectedShaders;
        public List<TransformationEntry> transformations;
        public boolean debugOutput;
    }

    private static List<Config> configs;

    public static void init() {
        if (IPGlobal.enableClippingMechanism) {
            configs = loadConfigFromYaml();
            if (configs == null) {
                LOGGER.warn("Shader Code Transformation config loading failed");
            }
            else {
                LOGGER.info("Shader Code Transformation loaded {} configs", configs.size());
            }
        }
        else {
            LOGGER.info("Shader Transformation Disabled");
        }
    }

    /**
     * Parse the YAML config file manually without snakeyaml.
     * The YAML structure is simple enough to parse with a line-based approach.
     */
    @Nullable
    private static List<Config> loadConfigFromYaml() {
        try {
            InputStream inputStream = ShaderCodeTransformation.class.getResourceAsStream(
                "/assets/immersive_portals/shaders/shader_transformation.yaml"
            );
            if (inputStream == null) {
                LOGGER.error("Cannot find shader_transformation.yaml");
                return null;
            }

            String content;
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
                content = reader.lines().collect(Collectors.joining("\n"));
            }

            return parseYamlConfigs(content);
        }
        catch (Exception e) {
            LOGGER.error("Failed to load shader transformation config", e);
            return null;
        }
    }

    /**
     * Minimal YAML parser for the specific structure used in shader_transformation.yaml.
     * Handles the known structure: configs list with comment, type, affectedShaders, transformations, debugOutput.
     */
    @Nullable
    private static List<Config> parseYamlConfigs(String yamlContent) {
        List<Config> result = new ArrayList<>();
        String[] lines = yamlContent.split("\n");

        Config currentConfig = null;
        TransformationEntry currentEntry = null;
        String currentScalarField = null; // tracks multiline scalar like "pattern" or "replacement"
        StringBuilder scalarBuilder = null;
        int scalarIndent = -1;
        // Track which list section we're currently in (affectedShaders vs transformations)
        String currentListSection = null; // "affectedShaders" or "transformations"

        for (int i = 0; i < lines.length; i++) {
            String line = lines[i];
            String trimmed = line.trim();

            // skip empty lines and YAML document markers
            if (trimmed.isEmpty() || trimmed.equals("---")) {
                // if we're collecting a multiline scalar, empty line may be part of it
                if (currentScalarField != null && scalarBuilder != null) {
                    scalarBuilder.append("\n");
                }
                continue;
            }

            // skip comments (lines starting with #)
            if (trimmed.startsWith("#")) {
                continue;
            }

            int indent = getIndent(line);

            // Finish multiline scalar if indent decreased below the scalar's indent
            if (currentScalarField != null && scalarBuilder != null && indent <= scalarIndent) {
                finishScalar(currentEntry, currentScalarField, scalarBuilder.toString());
                currentScalarField = null;
                scalarBuilder = null;
            }

            // Continue multiline scalar
            if (currentScalarField != null && scalarBuilder != null) {
                if (scalarBuilder.length() > 0) {
                    scalarBuilder.append("\n");
                }
                scalarBuilder.append(trimmed);
                continue;
            }

            // Top-level "configs:" key
            if (trimmed.equals("configs:")) {
                continue;
            }

            // New config entry (list item at indent 2)
            if (trimmed.startsWith("- ") && indent == 2) {
                if (currentConfig != null) {
                    result.add(currentConfig);
                }
                currentConfig = new Config();
                currentConfig.affectedShaders = new HashSet<>();
                currentConfig.transformations = new ArrayList<>();
                currentConfig.debugOutput = false;
                currentEntry = null;
                currentListSection = null;

                // The line may contain a key-value after "- "
                String afterDash = trimmed.substring(2).trim();
                if (!afterDash.isEmpty()) {
                    parseConfigField(currentConfig, afterDash);
                }
                continue;
            }

            // Config fields (indent 4, not a list item)
            if (currentConfig != null && indent >= 4 && !trimmed.startsWith("- ")) {
                if (trimmed.startsWith("comment:") || trimmed.startsWith("type:") ||
                    trimmed.startsWith("debugOutput:")) {
                    parseConfigField(currentConfig, trimmed);
                    currentListSection = null;
                    continue;
                }
                if (trimmed.equals("affectedShaders:")) {
                    currentListSection = "affectedShaders";
                    continue;
                }
                if (trimmed.equals("transformations:")) {
                    currentListSection = "transformations";
                    continue;
                }
                // Transformation entry fields (pattern, replacement, comment) at indent 6+
                if (currentEntry != null) {
                    if (trimmed.startsWith("pattern:")) {
                        String value = trimmed.substring("pattern:".length()).trim();
                        if (value.startsWith("|-") || value.isEmpty()) {
                            // multiline block scalar (with |- or implicit)
                            currentScalarField = "pattern";
                            scalarBuilder = new StringBuilder();
                            scalarIndent = indent;
                        }
                        else {
                            currentEntry.pattern = unquoteYaml(value);
                        }
                        continue;
                    }
                    if (trimmed.startsWith("replacement:")) {
                        String value = trimmed.substring("replacement:".length()).trim();
                        if (value.startsWith("|-") || value.isEmpty()) {
                            // multiline block scalar (with |- or implicit)
                            currentScalarField = "replacement";
                            scalarBuilder = new StringBuilder();
                            scalarIndent = indent;
                        }
                        else {
                            currentEntry.replacement = unquoteYaml(value);
                        }
                        continue;
                    }
                    if (trimmed.startsWith("comment:")) {
                        currentEntry.comment = trimmed.substring("comment:".length()).trim();
                        continue;
                    }
                }
            }

            // List items at indent 6
            if (currentConfig != null && trimmed.startsWith("- ") && indent == 6) {
                if ("affectedShaders".equals(currentListSection)) {
                    // Affected shader name
                    String shader = trimmed.substring(2).trim();
                    // remove trailing quotes/commas that may be in the YAML
                    shader = shader.replace("\"", "").replace(",", "").trim();
                    currentConfig.affectedShaders.add(shader);
                    continue;
                }
                else if ("transformations".equals(currentListSection)) {
                    // New transformation entry
                    currentEntry = new TransformationEntry();
                    currentConfig.transformations.add(currentEntry);
                    String afterDash = trimmed.substring(2).trim();
                    if (afterDash.startsWith("pattern:")) {
                        String value = afterDash.substring("pattern:".length()).trim();
                        if (value.startsWith("|-") || value.isEmpty()) {
                            currentScalarField = "pattern";
                            scalarBuilder = new StringBuilder();
                            scalarIndent = indent;
                        }
                        else {
                            currentEntry.pattern = unquoteYaml(value);
                        }
                    }
                    else if (afterDash.startsWith("comment:")) {
                        currentEntry.comment = afterDash.substring("comment:".length()).trim();
                    }
                    continue;
                }
            }
        }

        // Finish any remaining scalar
        if (currentScalarField != null && scalarBuilder != null && currentEntry != null) {
            finishScalar(currentEntry, currentScalarField, scalarBuilder.toString());
        }

        // Add last config
        if (currentConfig != null) {
            result.add(currentConfig);
        }

        return result;
    }

    private static void finishScalar(TransformationEntry entry, String field, String value) {
        if (entry == null) return;
        if ("pattern".equals(field)) {
            entry.pattern = value;
        }
        else if ("replacement".equals(field)) {
            entry.replacement = value;
        }
    }

    private static void parseConfigField(Config config, String trimmed) {
        if (trimmed.startsWith("comment:")) {
            config.comment = trimmed.substring("comment:".length()).trim();
        }
        else if (trimmed.startsWith("type:")) {
            String typeStr = trimmed.substring("type:".length()).trim();
            config.type = ShaderType.valueOf(typeStr);
        }
        else if (trimmed.startsWith("debugOutput:")) {
            String val = trimmed.substring("debugOutput:".length()).trim();
            config.debugOutput = "true".equalsIgnoreCase(val);
        }
    }

    private static int getIndent(String line) {
        int count = 0;
        for (char c : line.toCharArray()) {
            if (c == ' ') count++;
            else break;
        }
        return count;
    }

    private static String unquoteYaml(String s) {
        if (s.startsWith("\"") && s.endsWith("\"")) {
            return processEscapes(s.substring(1, s.length() - 1));
        }
        if (s.startsWith("'") && s.endsWith("'")) {
            return s.substring(1, s.length() - 1);
        }
        return s;
    }

    private static String processEscapes(String s) {
        return s.replace("\\n", "\n").replace("\\t", "\t").replace("\\\\", "\\");
    }

    /**
     * Transform shader code by applying regex-based transformations.
     * Used for injecting clipping plane uniforms and gl_ClipDistance into shaders.
     */
    private static boolean ip_triedLazyInit = false;

    public static String transform(ShaderType shaderType, String shaderId, String inputCode) {
        // Lazy init: shaders may be compiled before init() is called during
        // mod setup. The config loads from a classpath resource, so it's
        // available at any time — no need to wait for mod init.
        if (configs == null && !ip_triedLazyInit) {
            ip_triedLazyInit = true;
            configs = loadConfigFromYaml();
            if (configs != null) {
                LOGGER.info("Shader Code Transformation lazy-loaded {} configs", configs.size());
            }
        }
        if (configs == null) {
            return inputCode;
        }

        Config selected = getConfig(shaderType, shaderId);

        if (selected == null) {
            return inputCode;
        }

        String result = inputCode;

        for (TransformationEntry entry : selected.transformations) {
            result = result.replaceAll(entry.pattern, entry.replacement);
        }

        if (selected.debugOutput) {
            LOGGER.info("Shader Transformed {}\n{}", shaderId, result);
        }

        return result;
    }

    @Nullable
    private static Config getConfig(ShaderType shaderType, String shaderId) {
        return configs.stream().filter(
            config -> config.type == shaderType &&
                config.affectedShaders.contains(shaderId)
        ).findFirst().orElse(null);
    }

    public static boolean shouldAddUniform(String shaderName) {
        if (configs == null) {
            LOGGER.info("Shader Transform Skipping {} in shouldAddUniform", shaderName);
            return false;
        }

        return configs.stream().anyMatch(config -> config.affectedShaders.contains(shaderName));
    }
}
