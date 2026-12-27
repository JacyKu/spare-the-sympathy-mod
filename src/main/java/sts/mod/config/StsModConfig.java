package sts.mod.config;

import me.shedaniel.autoconfig.ConfigData;
import me.shedaniel.autoconfig.annotation.Config;
import me.shedaniel.autoconfig.annotation.ConfigEntry;
import sts.mod.api.StsConfig;

@Config(name = "sparethesympathy")
public class StsModConfig implements ConfigData {
	@ConfigEntry.Category("general")
	@ConfigEntry.Gui.Tooltip
	public String siteUrl = StsConfig.DEFAULT_SITE_URL;

	// Each armoury button anchors to the left or right edge of the Mechanical
	// Armory window; x/y are offsets from that anchor. Ctrl+dragging a button
	// in-game writes its offsets back here, so the config screen always shows
	// the current position.

	@ConfigEntry.Category("armouryButtons")
	@ConfigEntry.Gui.Tooltip
	public boolean exportOnLeft = false;
	@ConfigEntry.Category("armouryButtons")
	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = -400, max = 400)
	public int exportX = 0;
	@ConfigEntry.Category("armouryButtons")
	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = -400, max = 400)
	public int exportY = 0;

	@ConfigEntry.Category("armouryButtons")
	@ConfigEntry.Gui.Tooltip
	public boolean saveOnLeft = false;
	@ConfigEntry.Category("armouryButtons")
	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = -400, max = 400)
	public int saveX = 0;
	@ConfigEntry.Category("armouryButtons")
	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = -400, max = 400)
	public int saveY = 26;

	@ConfigEntry.Category("armouryButtons")
	@ConfigEntry.Gui.Tooltip
	public boolean linkOnLeft = false;
	@ConfigEntry.Category("armouryButtons")
	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = -400, max = 400)
	public int linkX = 0;
	@ConfigEntry.Category("armouryButtons")
	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = -400, max = 400)
	public int linkY = 52;

	// The /ps, /pa and /vc view buttons keep their default layout as their
	// anchor; x/y are offsets from it. Ctrl+dragging a button in-game writes
	// its offsets back here.

	@ConfigEntry.Category("viewerButtons")
	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = -400, max = 400)
	public int viewStatsX = 0;
	@ConfigEntry.Category("viewerButtons")
	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = -400, max = 400)
	public int viewStatsY = 0;

	@ConfigEntry.Category("viewerButtons")
	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = -400, max = 400)
	public int viewAbilitiesX = 0;
	@ConfigEntry.Category("viewerButtons")
	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = -400, max = 400)
	public int viewAbilitiesY = 0;

	@ConfigEntry.Category("viewerButtons")
	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = -400, max = 400)
	public int viewCharmsX = 0;
	@ConfigEntry.Category("viewerButtons")
	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = -400, max = 400)
	public int viewCharmsY = 0;

	@ConfigEntry.Category("viewerButtons")
	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = -400, max = 400)
	public int viewNextX = 0;
	@ConfigEntry.Category("viewerButtons")
	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = -400, max = 400)
	public int viewNextY = 0;

	@ConfigEntry.Category("viewerButtons")
	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = -400, max = 400)
	public int viewUploadX = 0;
	@ConfigEntry.Category("viewerButtons")
	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = -400, max = 400)
	public int viewUploadY = 0;

	@ConfigEntry.Category("viewerButtons")
	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = -400, max = 400)
	public int viewExportX = 0;
	@ConfigEntry.Category("viewerButtons")
	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = -400, max = 400)
	public int viewExportY = 0;

	// Skill selection helper: a build-link input and a row of the build's
	// skill buttons shown while the Class Selection GUI is open. Positions are
	// absolute scaled-screen coordinates.

	@ConfigEntry.Category("skillPicker")
	@ConfigEntry.Gui.Tooltip
	public boolean skillPickerEnabled = true;
	@ConfigEntry.Category("skillPicker")
	@ConfigEntry.Gui.Tooltip
	public boolean skillPickerBorderOnly = false;
	@ConfigEntry.Category("skillPicker")
	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = -400, max = 400)
	public int skillPickerLinkX = 6;
	@ConfigEntry.Category("skillPicker")
	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = -400, max = 400)
	public int skillPickerLinkY = 6;
	@ConfigEntry.Category("skillPicker")
	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = -400, max = 400)
	public int skillPickerRowX = 6;
	@ConfigEntry.Category("skillPicker")
	@ConfigEntry.Gui.Tooltip
	@ConfigEntry.BoundedDiscrete(min = -400, max = 400)
	public int skillPickerRowY = 30;
	@ConfigEntry.Category("skillPicker")
	@ConfigEntry.Gui.Tooltip
	public String skillPickerHighlightColor = "#FFD24A";
	@ConfigEntry.Category("skillPicker")
	@ConfigEntry.Gui.Tooltip
	public String skillPickerSpecHighlightColor = "#FF6AD5";
	@ConfigEntry.Category("skillPicker")
	@ConfigEntry.Gui.Tooltip
	public String skillPickerEnhancementHighlightColor = "#7CC4FF";

	@Override
	public void validatePostLoad() throws ValidationException {
		this.siteUrl = StsConfig.normalizeSiteUrl(this.siteUrl);
		this.exportX = StsConfig.clampOffset(this.exportX);
		this.exportY = StsConfig.clampOffset(this.exportY);
		this.saveX = StsConfig.clampOffset(this.saveX);
		this.saveY = StsConfig.clampOffset(this.saveY);
		this.linkX = StsConfig.clampOffset(this.linkX);
		this.linkY = StsConfig.clampOffset(this.linkY);
		this.viewStatsX = StsConfig.clampOffset(this.viewStatsX);
		this.viewStatsY = StsConfig.clampOffset(this.viewStatsY);
		this.viewAbilitiesX = StsConfig.clampOffset(this.viewAbilitiesX);
		this.viewAbilitiesY = StsConfig.clampOffset(this.viewAbilitiesY);
		this.viewCharmsX = StsConfig.clampOffset(this.viewCharmsX);
		this.viewCharmsY = StsConfig.clampOffset(this.viewCharmsY);
		this.viewNextX = StsConfig.clampOffset(this.viewNextX);
		this.viewNextY = StsConfig.clampOffset(this.viewNextY);
		this.viewUploadX = StsConfig.clampOffset(this.viewUploadX);
		this.viewUploadY = StsConfig.clampOffset(this.viewUploadY);
		this.viewExportX = StsConfig.clampOffset(this.viewExportX);
		this.viewExportY = StsConfig.clampOffset(this.viewExportY);
		this.skillPickerLinkX = StsConfig.clampOffset(this.skillPickerLinkX);
		this.skillPickerLinkY = StsConfig.clampOffset(this.skillPickerLinkY);
		this.skillPickerRowX = StsConfig.clampOffset(this.skillPickerRowX);
		this.skillPickerRowY = StsConfig.clampOffset(this.skillPickerRowY);
	}
}
