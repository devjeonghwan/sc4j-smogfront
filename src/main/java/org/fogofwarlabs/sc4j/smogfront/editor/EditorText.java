package org.fogofwarlabs.sc4j.smogfront.editor;

import org.fogofwarlabs.sc4j.base.text.TranslatedText;
import org.jetbrains.annotations.NotNull;

import java.util.Locale;

/**
 * Names the texts of the map editor by their key in the editor's translation table ({@link EditorTexts}): {@code smogfront/text/editor.properties}
 * in English and one file per other language. A text with {@code {0}}, {@code {1}}, ... placeholders takes values through
 * {@link EditorTexts#format}. Each constant's comment gives its English text.
 */
public enum EditorText implements TranslatedText {
    /**
     * {@code Map Editor}.
     */
    TITLE_ENTRY,
    /**
     * {@code Tool}.
     */
    TOOL,
    /**
     * {@code Ground}.
     */
    TOOL_GROUND,
    /**
     * {@code Smog}.
     */
    TOOL_SMOG,
    /**
     * {@code Objects}.
     */
    TOOL_OBJECTS,
    /**
     * {@code Units}.
     */
    TOOL_UNITS,
    /**
     * {@code Starts}.
     */
    TOOL_STARTS,
    /**
     * {@code Decals}.
     */
    TOOL_DECALS,
    /**
     * {@code Map}.
     */
    TOOL_MAP,
    /**
     * {@code Ground}.
     */
    GROUND,
    /**
     * {@code Brush}.
     */
    BRUSH,
    /**
     * {@code Level}.
     */
    LEVEL,
    /**
     * {@code Object}.
     */
    OBJECT,
    /**
     * {@code Unit}.
     */
    UNIT,
    /**
     * {@code Player}.
     */
    PLAYER,
    /**
     * {@code Player {0}}.
     */
    PLAYER_NUMBER,
    /**
     * {@code Decal}.
     */
    DECAL,
    /**
     * {@code Name}.
     */
    NAME,
    /**
     * {@code Players}.
     */
    PLAYERS,
    /**
     * {@code Size}.
     */
    SIZE,
    /**
     * {@code {0} x {1}}.
     */
    SIZE_VALUE,
    /**
     * {@code Tileset}.
     */
    TILESET,
    /**
     * {@code Right click removes.}.
     */
    HINT_REMOVE,
    /**
     * {@code {0} (changed)}.
     */
    CHANGED,
    /**
     * {@code New}.
     */
    NEW,
    /**
     * {@code Open}.
     */
    OPEN,
    /**
     * {@code Save}.
     */
    SAVE,
    /**
     * {@code Test play}.
     */
    TEST_PLAY,
    /**
     * {@code Undo}.
     */
    UNDO,
    /**
     * {@code Redo}.
     */
    REDO,
    /**
     * {@code Checks}.
     */
    CHECKS,
    /**
     * {@code Exit}.
     */
    EXIT,
    /**
     * {@code Create}.
     */
    CREATE,
    /**
     * {@code Cancel}.
     */
    CANCEL,
    /**
     * {@code Close}.
     */
    CLOSE,
    /**
     * {@code New map}.
     */
    NEW_TITLE,
    /**
     * {@code New map}.
     */
    NEW_NAME,
    /**
     * {@code Open map}.
     */
    OPEN_TITLE,
    /**
     * {@code {0} (game map)}.
     */
    OPEN_GAME_MAP,
    /**
     * {@code No maps yet.}.
     */
    OPEN_EMPTY,
    /**
     * {@code Map checks}.
     */
    CHECKS_TITLE,
    /**
     * {@code Saved as {0}.}.
     */
    SAVED,
    /**
     * {@code Could not save the map: {0}}.
     */
    SAVE_FAILED,
    /**
     * {@code Could not open the map: {0}}.
     */
    OPEN_FAILED,
    /**
     * {@code Place a start for player 1 and at least one more start to test play.}.
     */
    TEST_NEEDS_STARTS,
    /**
     * {@code Player 1 must be played by a person to test play.}.
     */
    TEST_NEEDS_PERSON,
    /**
     * {@code Could not start the test: {0}}.
     */
    TEST_FAILED,
    /**
     * {@code Discard the unsaved changes?}.
     */
    DISCARD_QUESTION,
    /**
     * {@code Discard}.
     */
    DISCARD,
    /**
     * {@code Keep editing}.
     */
    KEEP,
    /**
     * {@code OK}.
     */
    CHECK_PASSED,
    /**
     * {@code Problem}.
     */
    CHECK_FAILED,
    /**
     * {@code Symmetry}.
     */
    CHECK_SYMMETRY,
    /**
     * {@code Differs in {0}}.
     */
    CHECK_SYMMETRY_DIFFERS,
    /**
     * {@code ground}.
     */
    CHECK_PART_GROUND,
    /**
     * {@code objects}.
     */
    CHECK_PART_OBJECTS,
    /**
     * {@code starts}.
     */
    CHECK_PART_STARTS,
    /**
     * {@code smog}.
     */
    CHECK_PART_SMOG,
    /**
     * {@code Pockets}.
     */
    CHECK_POCKETS,
    /**
     * {@code Separate areas: {0}}.
     */
    CHECK_POCKETS_VALUE,
    /**
     * {@code Lanes}.
     */
    CHECK_LANES,
    /**
     * {@code Crawler joins {0} of {1}, wide lane {2} of {3}}.
     */
    CHECK_LANES_VALUE,
    /**
     * {@code Base sites}.
     */
    CHECK_HALLS,
    /**
     * {@code {0} of {1} starts fit a base, {2} of {3} fields have a site}.
     */
    CHECK_HALLS_VALUE,
    /**
     * {@code Locations}.
     */
    TOOL_LOCATIONS,
    /**
     * {@code Location}.
     */
    LOCATION,
    /**
     * {@code Location {0}}.
     */
    LOCATION_NAME,
    /**
     * {@code Drag to draw. Right click removes.}.
     */
    HINT_LOCATIONS,
    /**
     * {@code Mode}.
     */
    MODE,
    /**
     * {@code Melee}.
     */
    MODE_MELEE,
    /**
     * {@code Custom}.
     */
    MODE_CUSTOM,
    /**
     * {@code Triggers}.
     */
    TRIGGERS,
    /**
     * {@code Name}.
     */
    FORCE_NAME,
    /**
     * {@code Type}.
     */
    TYPE,
    /**
     * {@code Neutral}.
     */
    NEUTRAL,
    /**
     * {@code Select}.
     */
    TOOL_SELECT,
    /**
     * {@code File}.
     */
    MENU_FILE,
    /**
     * {@code Edit}.
     */
    MENU_EDIT,
    /**
     * {@code View}.
     */
    MENU_VIEW,
    /**
     * {@code Map}.
     */
    MENU_MAP,
    /**
     * {@code Scenario}.
     */
    MENU_SCENARIO,
    /**
     * {@code Test}.
     */
    MENU_TEST,
    /**
     * {@code Save as}.
     */
    SAVE_AS,
    /**
     * {@code Cut}.
     */
    CUT,
    /**
     * {@code Copy}.
     */
    COPY,
    /**
     * {@code Paste}.
     */
    PASTE,
    /**
     * {@code Duplicate}.
     */
    DUPLICATE,
    /**
     * {@code Delete}.
     */
    DELETE,
    /**
     * {@code Select all}.
     */
    SELECT_ALL,
    /**
     * {@code Select none}.
     */
    SELECT_NONE,
    /**
     * {@code Grid}.
     */
    GRID,
    /**
     * {@code Palette}.
     */
    PALETTE,
    /**
     * {@code Properties}.
     */
    PROPERTIES,
    /**
     * {@code Fit map}.
     */
    FIT_MAP,
    /**
     * {@code Actual size}.
     */
    ACTUAL_SIZE,
    /**
     * {@code Map properties}.
     */
    MAP_PROPERTIES,
    /**
     * {@code Hide}.
     */
    HIDE,
    /**
     * {@code Search}.
     */
    SEARCH,
    /**
     * {@code No locations yet.}.
     */
    NO_LOCATIONS,
    /**
     * {@code No smog}.
     */
    SMOG_NONE,
    /**
     * {@code Level {0}}.
     */
    LEVEL_VALUE,
    /**
     * {@code Owner}.
     */
    OWNER,
    /**
     * {@code Amount}.
     */
    AMOUNT,
    /**
     * {@code Picture}.
     */
    PICTURE,
    /**
     * {@code Scale}.
     */
    SCALE,
    /**
     * {@code {0}%}.
     */
    PERCENT_VALUE,
    /**
     * {@code Position}.
     */
    POSITION,
    /**
     * {@code {0}, {1}}.
     */
    POSITION_VALUE,
    /**
     * {@code {0} selected}.
     */
    SELECTED_COUNT,
    /**
     * {@code Unit}.
     */
    KIND_UNIT,
    /**
     * {@code Object}.
     */
    KIND_OBJECT,
    /**
     * {@code Decal}.
     */
    KIND_DECAL,
    /**
     * {@code Start}.
     */
    KIND_START,
    /**
     * {@code Location}.
     */
    KIND_LOCATION,
    /**
     * {@code Cell {0}, {1}}.
     */
    STATUS_CELL,
    /**
     * {@code Unsaved changes}.
     */
    UNSAVED_TITLE,
    /**
     * {@code Save the changes to {0}?}.
     */
    SAVE_QUESTION,
    /**
     * {@code My maps}.
     */
    OWN_MAPS,
    /**
     * {@code Game maps}.
     */
    GAME_MAPS,
    /**
     * {@code File name}.
     */
    FILE_NAME,
    /**
     * {@code {0}, other forms}.
     */
    FORMS_GROUP,
    /**
     * {@code Minimap}.
     */
    MINIMAP,
    /**
     * {@code Mixed}.
     */
    MIXED,
    /**
     * {@code {0} more}.
     */
    MORE_KINDS,
    /**
     * {@code x{0}}.
     */
    TIMES_VALUE,
    /**
     * {@code {0} (other form)}.
     */
    FORM_NAME,
    /**
     * {@code Scale (%)}.
     */
    SCALE_PERCENT,
    /**
     * {@code Left}.
     */
    LEFT,
    /**
     * {@code Top}.
     */
    TOP,
    /**
     * {@code Width}.
     */
    WIDTH,
    /**
     * {@code Height}.
     */
    HEIGHT,
    /**
     * {@code X}.
     */
    POSITION_X,
    /**
     * {@code Y}.
     */
    POSITION_Y,
    /**
     * {@code Symmetry}.
     */
    SYMMETRY,
    /**
     * {@code No symmetry}.
     */
    SYMMETRY_OFF,
    /**
     * {@code Mirror left and right}.
     */
    SYMMETRY_LEFT_RIGHT,
    /**
     * {@code Mirror top and bottom}.
     */
    SYMMETRY_TOP_BOTTOM,
    /**
     * {@code Half turn}.
     */
    SYMMETRY_HALF_TURN,
    /**
     * {@code Quarter turns}.
     */
    SYMMETRY_QUARTER_TURN,
    /**
     * {@code Square brush}.
     */
    BRUSH_SQUARE,
    /**
     * {@code Round brush}.
     */
    BRUSH_ROUND,
    /**
     * {@code Brush}.
     */
    PAINT_BRUSH,
    /**
     * {@code Line}.
     */
    PAINT_LINE,
    /**
     * {@code Rectangle}.
     */
    PAINT_RECTANGLE,
    /**
     * {@code Fill}.
     */
    PAINT_FILL,
    /**
     * {@code Pick from the map}.
     */
    PAINT_PICK,
    /**
     * {@code Shape}.
     */
    SHAPE,
    /**
     * {@code Paint}.
     */
    PAINT,
    /**
     * {@code Smog}.
     */
    VIEW_SMOG,
    /**
     * {@code Units and objects}.
     */
    VIEW_UNITS,
    /**
     * {@code Decals}.
     */
    VIEW_DECALS,
    /**
     * {@code Locations}.
     */
    VIEW_LOCATIONS,
    /**
     * {@code Walkable ground}.
     */
    VIEW_WALKABLE,
    /**
     * {@code {0} players}.
     */
    PLAYER_COUNT,
    /**
     * {@code Recovery copy}.
     */
    RECOVERY_TITLE,
    /**
     * {@code Unsaved changes from the last session were kept.}.
     */
    RECOVERY_QUESTION,
    /**
     * {@code Restore}.
     */
    RESTORE,
    /**
     * {@code Restored the unsaved changes.}.
     */
    RECOVERY_RESTORED,
    /**
     * {@code Could not keep a recovery copy: {0}}.
     */
    RECOVERY_FAILED,
    /**
     * {@code Click a location on the map.}.
     */
    PICK_LOCATION,
    /**
     * {@code Click a named unit on the map.}.
     */
    PICK_UNIT,
    /**
     * {@code Players, forces and variables}.
     */
    SCENARIO_PAGE,
    /**
     * {@code Replace map}.
     */
    REPLACE_TITLE,
    /**
     * {@code Replace the map {0}?}.
     */
    REPLACE_QUESTION,
    /**
     * {@code Replace}.
     */
    REPLACE,
    /**
     * {@code Recent maps}.
     */
    RECENT_MAPS,
    /**
     * {@code Game map}.
     */
    GAME_MAP,
    /**
     * {@code Note}.
     */
    CHECK_NOTE,
    /**
     * {@code No problems found}.
     */
    CHECKS_CLEAN;

    private final @NotNull String translationKey;

    EditorText() {
        this.translationKey = this.name().toLowerCase(Locale.ROOT);
    }

    /**
     * @return the key of the text in its catalog, the lowercase name of the constant
     */
    @Override
    public @NotNull String getTranslationKey() {
        return this.translationKey;
    }
}
