package com.magicbee.ctnhmana.registry;

import com.magicbee.ctnhmana.client.model.CollapseModel;
import com.magicbee.ctnhmana.client.model.CollapserModel;
import com.magicbee.ctnhmana.client.model.MagicCubeModel;
import com.magicbee.ctnhmana.client.model.ModelDefinition;
import com.magicbee.ctnhmana.client.model.NullBodyModel;

public class CMModelLayers {

    public static void init() {};

    public static final ModelDefinition COLLAPSE = new ModelDefinition("collapse", CollapseModel::createBodyLayer);
    public static final ModelDefinition NULL_BODY = new ModelDefinition("null_body", NullBodyModel::createBodyLayer);
    public static final ModelDefinition COLLAPSER = new ModelDefinition("collapser", CollapserModel::createBodyLayer);

    public static ModelDefinition MAGIC_CUBE_MODEL = new ModelDefinition("magic_cube", MagicCubeModel::createBodyLayer);
}
