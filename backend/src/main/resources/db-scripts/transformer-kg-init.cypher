// --- 变压器 GraphRAG 初始化脚本 ---
// 说明：统一使用 MERGE，节点保留 name 属性，并补充 id 属性便于前端/后端统一渲染。

// --- 基础设备与部件 ---
MERGE (t:Transformer {name: '主变压器'}) SET t.id = 'transformer-main'
MERGE (core:Component {name: '铁芯'}) SET core.id = 'component-core'
MERGE (winding:Component {name: '绕组'}) SET winding.id = 'component-winding'
MERGE (bushing:Component {name: '套管'}) SET bushing.id = 'component-bushing'
MERGE (insulation:Component {name: '绝缘系统'}) SET insulation.id = 'component-insulation'
MERGE (cooling:Component {name: '冷却系统'}) SET cooling.id = 'component-cooling'
MERGE (tapChanger:Component {name: '分接开关'}) SET tapChanger.id = 'component-tap-changer'
MERGE (lead:Component {name: '引线'}) SET lead.id = 'component-lead'
MERGE (radiator:Component {name: '散热器'}) SET radiator.id = 'component-radiator'
MERGE (fan:Component {name: '风机'}) SET fan.id = 'component-fan'
MERGE (oilPump:Component {name: '油泵'}) SET oilPump.id = 'component-oil-pump'
;

// --- 故障节点 ---
MERGE (fCoreGround:Fault {name: '铁芯多点接地'}) SET fCoreGround.id = 'fault-core-ground'
MERGE (fCoreHot:Fault {name: '铁芯局部过热'}) SET fCoreHot.id = 'fault-core-overheat'
MERGE (fWindingDeform:Fault {name: '绕组变形'}) SET fWindingDeform.id = 'fault-winding-deformation'
MERGE (fTurnShort:Fault {name: '匝间短路'}) SET fTurnShort.id = 'fault-turn-short'
MERGE (fWindingAging:Fault {name: '绕组绝缘老化'}) SET fWindingAging.id = 'fault-winding-aging'
MERGE (fBushingWet:Fault {name: '套管绝缘受潮'}) SET fBushingWet.id = 'fault-bushing-moisture'
MERGE (fBushingPd:Fault {name: '套管局部放电'}) SET fBushingPd.id = 'fault-bushing-pd'
MERGE (fBushingGround:Fault {name: '末屏接地异常'}) SET fBushingGround.id = 'fault-bushing-ground'
MERGE (fPaperAging:Fault {name: '油纸绝缘老化'}) SET fPaperAging.id = 'fault-paper-aging'
MERGE (fOilBad:Fault {name: '油质劣化'}) SET fOilBad.id = 'fault-oil-deterioration'
MERGE (fInsulationPd:Fault {name: '局部放电'}) SET fInsulationPd.id = 'fault-insulation-pd'
MERGE (fCoolingAbnormal:Fault {name: '冷却系统异常'}) SET fCoolingAbnormal.id = 'fault-cooling-abnormal'
MERGE (fOverheat:Fault {name: '过热故障'}) SET fOverheat.id = 'fault-overheat'
MERGE (fBadContact:Fault {name: '接触不良'}) SET fBadContact.id = 'fault-bad-contact'
MERGE (fMechanicalStuck:Fault {name: '机械卡涩'}) SET fMechanicalStuck.id = 'fault-mechanical-stuck'
MERGE (fTapHot:Fault {name: '分接开关过热'}) SET fTapHot.id = 'fault-tap-overheat'
MERGE (fLeadHot:Fault {name: '引线接头过热'}) SET fLeadHot.id = 'fault-lead-overheat'
;

// --- 现象节点 ---
MERGE (pGas:Phenomenon {name: '轻瓦斯频繁动作'}) SET pGas.id = 'phen-gas-alarm'
MERGE (pCoreClampHot:Phenomenon {name: '铁芯夹件发热'}) SET pCoreClampHot.id = 'phen-core-clamp-hot'
MERGE (pOilTempHigh:Phenomenon {name: '油温异常升高'}) SET pOilTempHigh.id = 'phen-oil-temp-high'
MERGE (pHeavyGas:Phenomenon {name: '外部短路后重瓦斯动作'}) SET pHeavyGas.id = 'phen-heavy-gas-after-short'
MERGE (pNoise:Phenomenon {name: '异音'}) SET pNoise.id = 'phen-abnormal-noise'
MERGE (pDielectricRise:Phenomenon {name: '介损升高'}) SET pDielectricRise.id = 'phen-dielectric-rise'
MERGE (pCapacitanceShift:Phenomenon {name: '电容量变化超标'}) SET pCapacitanceShift.id = 'phen-capacitance-shift'
MERGE (pFlashTrace:Phenomenon {name: '表面破损或闪络痕迹'}) SET pFlashTrace.id = 'phen-flash-trace'
MERGE (pBushingHot:Phenomenon {name: '套管发热'}) SET pBushingHot.id = 'phen-bushing-hot'
MERGE (pOilLeak:Phenomenon {name: '渗漏油'}) SET pOilLeak.id = 'phen-oil-leak'
MERGE (pOilDark:Phenomenon {name: '油色变深'}) SET pOilDark.id = 'phen-oil-dark'
MERGE (pOilTurbid:Phenomenon {name: '绝缘油浑浊'}) SET pOilTurbid.id = 'phen-oil-turbid'
MERGE (pRadiatorDelta:Phenomenon {name: '散热器温差异常'}) SET pRadiatorDelta.id = 'phen-radiator-delta'
MERGE (pFanStop:Phenomenon {name: '风机停转'}) SET pFanStop.id = 'phen-fan-stop'
MERGE (pOilCycleFault:Phenomenon {name: '强迫油循环故障'}) SET pOilCycleFault.id = 'phen-oil-cycle-fault'
MERGE (pTapFail:Phenomenon {name: '调压失败'}) SET pTapFail.id = 'phen-tap-fail'
MERGE (pGasRelay:Phenomenon {name: '轻重瓦斯继电器动作'}) SET pGasRelay.id = 'phen-gas-relay-trip'
;

// --- 监测量节点 ---
MERGE (mCoreCurrent:Monitor {name: '铁芯接地电流异常'}) SET mCoreCurrent.id = 'monitor-core-current'
MERGE (mHydrocarbon:Monitor {name: '总烃超标'}) SET mHydrocarbon.id = 'monitor-total-hydrocarbon'
MERGE (mTopOilTemp:Monitor {name: '顶层油温升高'}) SET mTopOilTemp.id = 'monitor-top-oil-temp'
MERGE (mGasRise:Monitor {name: 'H2与C2H2突增'}) SET mGasRise.id = 'monitor-gas-rise'
MERGE (mFra:Monitor {name: '频率响应异常'}) SET mFra.id = 'monitor-fra-abnormal'
MERGE (mDcResistance:Monitor {name: '直流电阻不平衡率超标'}) SET mDcResistance.id = 'monitor-dc-resistance'
MERGE (mDielectric:Monitor {name: '介损升高监测'}) SET mDielectric.id = 'monitor-dielectric'
MERGE (mCapacitance:Monitor {name: '电容量变化超标监测'}) SET mCapacitance.id = 'monitor-capacitance'
MERGE (mPdSignal:Monitor {name: '局放信号增强'}) SET mPdSignal.id = 'monitor-pd-signal'
MERGE (mCOCO2:Monitor {name: 'CO与CO2异常升高'}) SET mCOCO2.id = 'monitor-co-co2'
MERGE (mBreakdown:Monitor {name: '击穿电压下降'}) SET mBreakdown.id = 'monitor-breakdown'
MERGE (mWater:Monitor {name: '微水含量超标'}) SET mWater.id = 'monitor-water'
MERGE (mFanCurrent:Monitor {name: '风扇电流异常'}) SET mFanCurrent.id = 'monitor-fan-current'
MERGE (mPumpCurrent:Monitor {name: '油泵电流异常'}) SET mPumpCurrent.id = 'monitor-pump-current'
MERGE (mC2H2:Monitor {name: 'C2H2突增'}) SET mC2H2.id = 'monitor-c2h2'
;

// --- 检测方法节点 ---
MERGE (tmGround:TestMethod {name: '接地电流测试'}) SET tmGround.id = 'test-ground-current'
MERGE (tmDga:TestMethod {name: 'DGA分析'}) SET tmDga.id = 'test-dga'
MERGE (tmHood:TestMethod {name: '吊罩检查'}) SET tmHood.id = 'test-hood-inspection'
MERGE (tmFra:TestMethod {name: '频响分析FRA'}) SET tmFra.id = 'test-fra'
MERGE (tmDc:TestMethod {name: '直流电阻测试'}) SET tmDc.id = 'test-dc-resistance'
MERGE (tmInsRes:TestMethod {name: '绝缘电阻测试'}) SET tmInsRes.id = 'test-insulation-resistance'
MERGE (tmDielectric:TestMethod {name: '介损试验'}) SET tmDielectric.id = 'test-dielectric-loss'
MERGE (tmInfrared:TestMethod {name: '红外测温'}) SET tmInfrared.id = 'test-infrared'
MERGE (tmOilTest:TestMethod {name: '油化验'}) SET tmOilTest.id = 'test-oil-analysis'
MERGE (tmInsulation:TestMethod {name: '绝缘试验'}) SET tmInsulation.id = 'test-insulation'
MERGE (tmAction:TestMethod {name: '动作试验'}) SET tmAction.id = 'test-action'
MERGE (tmOilQuality:TestMethod {name: '油质检测'}) SET tmOilQuality.id = 'test-oil-quality'
;

// --- 检修措施节点 ---
MERGE (mtClamp:Maintenance {name: '排查夹件绝缘'}) SET mtClamp.id = 'maint-core-clamp'
MERGE (mtCooling:Maintenance {name: '检查负荷与冷却系统'}) SET mtCooling.id = 'maint-cooling-check'
MERGE (mtOutage:Maintenance {name: '停电检查'}) SET mtOutage.id = 'maint-outage-inspection'
MERGE (mtWinding:Maintenance {name: '更换绕组评估'}) SET mtWinding.id = 'maint-winding-replace'
MERGE (mtBushing:Maintenance {name: '套管更换评估'}) SET mtBushing.id = 'maint-bushing-replace'
MERGE (mtFilterOil:Maintenance {name: '滤油处理'}) SET mtFilterOil.id = 'maint-filter-oil'
MERGE (mtDrying:Maintenance {name: '真空干燥'}) SET mtDrying.id = 'maint-vacuum-dry'
MERGE (mtRadiator:Maintenance {name: '清洁或更换散热器'}) SET mtRadiator.id = 'maint-radiator'
MERGE (mtTap:Maintenance {name: '检修分接开关触头'}) SET mtTap.id = 'maint-tap-contact'
MERGE (mtPumpFan:Maintenance {name: '更换故障风机或油泵'}) SET mtPumpFan.id = 'maint-fan-pump'
MERGE (mtLead:Maintenance {name: '紧固或更换引线接头'}) SET mtLead.id = 'maint-lead-joint'
;

// --- 设备包含关系 ---
MATCH (t:Transformer {name: '主变压器'})
MATCH (core:Component {name: '铁芯'})
MATCH (winding:Component {name: '绕组'})
MATCH (bushing:Component {name: '套管'})
MATCH (insulation:Component {name: '绝缘系统'})
MATCH (cooling:Component {name: '冷却系统'})
MATCH (tapChanger:Component {name: '分接开关'})
MATCH (lead:Component {name: '引线'})
MATCH (radiator:Component {name: '散热器'})
MATCH (fan:Component {name: '风机'})
MATCH (oilPump:Component {name: '油泵'})
MERGE (t)-[:CONTAINS]->(core)
MERGE (t)-[:CONTAINS]->(winding)
MERGE (t)-[:CONTAINS]->(bushing)
MERGE (t)-[:CONTAINS]->(insulation)
MERGE (t)-[:CONTAINS]->(cooling)
MERGE (t)-[:CONTAINS]->(tapChanger)
MERGE (t)-[:CONTAINS]->(lead)
MERGE (cooling)-[:CONTAINS]->(radiator)
MERGE (cooling)-[:CONTAINS]->(fan)
MERGE (cooling)-[:CONTAINS]->(oilPump)
;

// --- 部件到故障 ---
MATCH (core:Component {name: '铁芯'})
MATCH (winding:Component {name: '绕组'})
MATCH (bushing:Component {name: '套管'})
MATCH (insulation:Component {name: '绝缘系统'})
MATCH (cooling:Component {name: '冷却系统'})
MATCH (tapChanger:Component {name: '分接开关'})
MATCH (lead:Component {name: '引线'})
MATCH (fCoreGround:Fault {name: '铁芯多点接地'})
MATCH (fCoreHot:Fault {name: '铁芯局部过热'})
MATCH (fWindingDeform:Fault {name: '绕组变形'})
MATCH (fTurnShort:Fault {name: '匝间短路'})
MATCH (fWindingAging:Fault {name: '绕组绝缘老化'})
MATCH (fBushingWet:Fault {name: '套管绝缘受潮'})
MATCH (fBushingPd:Fault {name: '套管局部放电'})
MATCH (fBushingGround:Fault {name: '末屏接地异常'})
MATCH (fPaperAging:Fault {name: '油纸绝缘老化'})
MATCH (fOilBad:Fault {name: '油质劣化'})
MATCH (fInsulationPd:Fault {name: '局部放电'})
MATCH (fCoolingAbnormal:Fault {name: '冷却系统异常'})
MATCH (fOverheat:Fault {name: '过热故障'})
MATCH (fBadContact:Fault {name: '接触不良'})
MATCH (fMechanicalStuck:Fault {name: '机械卡涩'})
MATCH (fTapHot:Fault {name: '分接开关过热'})
MATCH (fLeadHot:Fault {name: '引线接头过热'})
MERGE (core)-[:POSSIBLE_FAULT]->(fCoreGround)
MERGE (core)-[:POSSIBLE_FAULT]->(fCoreHot)
MERGE (winding)-[:POSSIBLE_FAULT]->(fWindingDeform)
MERGE (winding)-[:POSSIBLE_FAULT]->(fTurnShort)
MERGE (winding)-[:POSSIBLE_FAULT]->(fWindingAging)
MERGE (bushing)-[:POSSIBLE_FAULT]->(fBushingWet)
MERGE (bushing)-[:POSSIBLE_FAULT]->(fBushingPd)
MERGE (bushing)-[:POSSIBLE_FAULT]->(fBushingGround)
MERGE (insulation)-[:POSSIBLE_FAULT]->(fPaperAging)
MERGE (insulation)-[:POSSIBLE_FAULT]->(fOilBad)
MERGE (insulation)-[:POSSIBLE_FAULT]->(fInsulationPd)
MERGE (cooling)-[:POSSIBLE_FAULT]->(fCoolingAbnormal)
MERGE (cooling)-[:POSSIBLE_FAULT]->(fOverheat)
MERGE (tapChanger)-[:POSSIBLE_FAULT]->(fBadContact)
MERGE (tapChanger)-[:POSSIBLE_FAULT]->(fMechanicalStuck)
MERGE (tapChanger)-[:POSSIBLE_FAULT]->(fTapHot)
MERGE (lead)-[:POSSIBLE_FAULT]->(fLeadHot)
;

// --- 故障到现象 ---
MATCH (fCoreGround:Fault {name: '铁芯多点接地'})
MATCH (fCoreHot:Fault {name: '铁芯局部过热'})
MATCH (fWindingDeform:Fault {name: '绕组变形'})
MATCH (fTurnShort:Fault {name: '匝间短路'})
MATCH (fWindingAging:Fault {name: '绕组绝缘老化'})
MATCH (fBushingWet:Fault {name: '套管绝缘受潮'})
MATCH (fBushingPd:Fault {name: '套管局部放电'})
MATCH (fBushingGround:Fault {name: '末屏接地异常'})
MATCH (fPaperAging:Fault {name: '油纸绝缘老化'})
MATCH (fOilBad:Fault {name: '油质劣化'})
MATCH (fInsulationPd:Fault {name: '局部放电'})
MATCH (fCoolingAbnormal:Fault {name: '冷却系统异常'})
MATCH (fOverheat:Fault {name: '过热故障'})
MATCH (fBadContact:Fault {name: '接触不良'})
MATCH (fMechanicalStuck:Fault {name: '机械卡涩'})
MATCH (fTapHot:Fault {name: '分接开关过热'})
MATCH (fLeadHot:Fault {name: '引线接头过热'})
MATCH (pGas:Phenomenon {name: '轻瓦斯频繁动作'})
MATCH (pCoreClampHot:Phenomenon {name: '铁芯夹件发热'})
MATCH (pOilTempHigh:Phenomenon {name: '油温异常升高'})
MATCH (pHeavyGas:Phenomenon {name: '外部短路后重瓦斯动作'})
MATCH (pNoise:Phenomenon {name: '异音'})
MATCH (pDielectricRise:Phenomenon {name: '介损升高'})
MATCH (pCapacitanceShift:Phenomenon {name: '电容量变化超标'})
MATCH (pFlashTrace:Phenomenon {name: '表面破损或闪络痕迹'})
MATCH (pBushingHot:Phenomenon {name: '套管发热'})
MATCH (pOilLeak:Phenomenon {name: '渗漏油'})
MATCH (pOilDark:Phenomenon {name: '油色变深'})
MATCH (pOilTurbid:Phenomenon {name: '绝缘油浑浊'})
MATCH (pRadiatorDelta:Phenomenon {name: '散热器温差异常'})
MATCH (pFanStop:Phenomenon {name: '风机停转'})
MATCH (pOilCycleFault:Phenomenon {name: '强迫油循环故障'})
MATCH (pTapFail:Phenomenon {name: '调压失败'})
MATCH (pGasRelay:Phenomenon {name: '轻重瓦斯继电器动作'})
MERGE (fCoreGround)-[:MANIFESTS_AS]->(pGas)
MERGE (fCoreGround)-[:MANIFESTS_AS]->(pCoreClampHot)
MERGE (fCoreHot)-[:MANIFESTS_AS]->(pCoreClampHot)
MERGE (fCoreHot)-[:MANIFESTS_AS]->(pOilTempHigh)
MERGE (fWindingDeform)-[:MANIFESTS_AS]->(pHeavyGas)
MERGE (fWindingDeform)-[:MANIFESTS_AS]->(pNoise)
MERGE (fTurnShort)-[:MANIFESTS_AS]->(pHeavyGas)
MERGE (fTurnShort)-[:MANIFESTS_AS]->(pOilTempHigh)
MERGE (fWindingAging)-[:MANIFESTS_AS]->(pNoise)
MERGE (fBushingWet)-[:MANIFESTS_AS]->(pDielectricRise)
MERGE (fBushingWet)-[:MANIFESTS_AS]->(pOilLeak)
MERGE (fBushingPd)-[:MANIFESTS_AS]->(pFlashTrace)
MERGE (fBushingPd)-[:MANIFESTS_AS]->(pBushingHot)
MERGE (fBushingGround)-[:MANIFESTS_AS]->(pCapacitanceShift)
MERGE (fPaperAging)-[:MANIFESTS_AS]->(pOilDark)
MERGE (fPaperAging)-[:MANIFESTS_AS]->(pOilTurbid)
MERGE (fOilBad)-[:MANIFESTS_AS]->(pOilTurbid)
MERGE (fInsulationPd)-[:MANIFESTS_AS]->(pGasRelay)
MERGE (fCoolingAbnormal)-[:MANIFESTS_AS]->(pRadiatorDelta)
MERGE (fCoolingAbnormal)-[:MANIFESTS_AS]->(pFanStop)
MERGE (fCoolingAbnormal)-[:MANIFESTS_AS]->(pOilCycleFault)
MERGE (fOverheat)-[:MANIFESTS_AS]->(pOilTempHigh)
MERGE (fOverheat)-[:MANIFESTS_AS]->(pRadiatorDelta)
MERGE (fBadContact)-[:MANIFESTS_AS]->(pTapFail)
MERGE (fMechanicalStuck)-[:MANIFESTS_AS]->(pTapFail)
MERGE (fTapHot)-[:MANIFESTS_AS]->(pGasRelay)
MERGE (fLeadHot)-[:MANIFESTS_AS]->(pBushingHot)
;

// --- 监测量到故障 ---
MATCH (mCoreCurrent:Monitor {name: '铁芯接地电流异常'})
MATCH (mHydrocarbon:Monitor {name: '总烃超标'})
MATCH (mTopOilTemp:Monitor {name: '顶层油温升高'})
MATCH (mGasRise:Monitor {name: 'H2与C2H2突增'})
MATCH (mFra:Monitor {name: '频率响应异常'})
MATCH (mDcResistance:Monitor {name: '直流电阻不平衡率超标'})
MATCH (mDielectric:Monitor {name: '介损升高监测'})
MATCH (mCapacitance:Monitor {name: '电容量变化超标监测'})
MATCH (mPdSignal:Monitor {name: '局放信号增强'})
MATCH (mCOCO2:Monitor {name: 'CO与CO2异常升高'})
MATCH (mBreakdown:Monitor {name: '击穿电压下降'})
MATCH (mWater:Monitor {name: '微水含量超标'})
MATCH (mFanCurrent:Monitor {name: '风扇电流异常'})
MATCH (mPumpCurrent:Monitor {name: '油泵电流异常'})
MATCH (mC2H2:Monitor {name: 'C2H2突增'})
MATCH (fCoreGround:Fault {name: '铁芯多点接地'})
MATCH (fCoreHot:Fault {name: '铁芯局部过热'})
MATCH (fWindingDeform:Fault {name: '绕组变形'})
MATCH (fTurnShort:Fault {name: '匝间短路'})
MATCH (fBushingWet:Fault {name: '套管绝缘受潮'})
MATCH (fBushingPd:Fault {name: '套管局部放电'})
MATCH (fPaperAging:Fault {name: '油纸绝缘老化'})
MATCH (fOilBad:Fault {name: '油质劣化'})
MATCH (fInsulationPd:Fault {name: '局部放电'})
MATCH (fCoolingAbnormal:Fault {name: '冷却系统异常'})
MATCH (fOverheat:Fault {name: '过热故障'})
MATCH (fBadContact:Fault {name: '接触不良'})
MATCH (fTapHot:Fault {name: '分接开关过热'})
MERGE (mCoreCurrent)-[:INDICATES]->(fCoreGround)
MERGE (mHydrocarbon)-[:INDICATES]->(fCoreHot)
MERGE (mTopOilTemp)-[:INDICATES]->(fCoreHot)
MERGE (mFra)-[:INDICATES]->(fWindingDeform)
MERGE (mDcResistance)-[:INDICATES]->(fTurnShort)
MERGE (mGasRise)-[:INDICATES]->(fTurnShort)
MERGE (mDielectric)-[:INDICATES]->(fBushingWet)
MERGE (mCapacitance)-[:INDICATES]->(fBushingWet)
MERGE (mPdSignal)-[:INDICATES]->(fBushingPd)
MERGE (mCOCO2)-[:INDICATES]->(fPaperAging)
MERGE (mBreakdown)-[:INDICATES]->(fOilBad)
MERGE (mWater)-[:INDICATES]->(fOilBad)
MERGE (mPdSignal)-[:INDICATES]->(fInsulationPd)
MERGE (mTopOilTemp)-[:INDICATES]->(fCoolingAbnormal)
MERGE (mFanCurrent)-[:INDICATES]->(fCoolingAbnormal)
MERGE (mPumpCurrent)-[:INDICATES]->(fCoolingAbnormal)
MERGE (mTopOilTemp)-[:INDICATES]->(fOverheat)
MERGE (mGasRise)-[:INDICATES]->(fOverheat)
MERGE (mDcResistance)-[:INDICATES]->(fBadContact)
MERGE (mC2H2)-[:INDICATES]->(fTapHot)
;

// --- 故障到检测方法 ---
MATCH (fCoreGround:Fault {name: '铁芯多点接地'})
MATCH (fCoreHot:Fault {name: '铁芯局部过热'})
MATCH (fWindingDeform:Fault {name: '绕组变形'})
MATCH (fTurnShort:Fault {name: '匝间短路'})
MATCH (fWindingAging:Fault {name: '绕组绝缘老化'})
MATCH (fBushingWet:Fault {name: '套管绝缘受潮'})
MATCH (fBushingPd:Fault {name: '套管局部放电'})
MATCH (fPaperAging:Fault {name: '油纸绝缘老化'})
MATCH (fOilBad:Fault {name: '油质劣化'})
MATCH (fCoolingAbnormal:Fault {name: '冷却系统异常'})
MATCH (fOverheat:Fault {name: '过热故障'})
MATCH (fBadContact:Fault {name: '接触不良'})
MATCH (fMechanicalStuck:Fault {name: '机械卡涩'})
MATCH (fTapHot:Fault {name: '分接开关过热'})
MATCH (tmGround:TestMethod {name: '接地电流测试'})
MATCH (tmDga:TestMethod {name: 'DGA分析'})
MATCH (tmHood:TestMethod {name: '吊罩检查'})
MATCH (tmFra:TestMethod {name: '频响分析FRA'})
MATCH (tmDc:TestMethod {name: '直流电阻测试'})
MATCH (tmInsRes:TestMethod {name: '绝缘电阻测试'})
MATCH (tmDielectric:TestMethod {name: '介损试验'})
MATCH (tmInfrared:TestMethod {name: '红外测温'})
MATCH (tmOilTest:TestMethod {name: '油化验'})
MATCH (tmInsulation:TestMethod {name: '绝缘试验'})
MATCH (tmAction:TestMethod {name: '动作试验'})
MATCH (tmOilQuality:TestMethod {name: '油质检测'})
MERGE (fCoreGround)-[:USES_TEST]->(tmGround)
MERGE (fCoreGround)-[:USES_TEST]->(tmHood)
MERGE (fCoreHot)-[:USES_TEST]->(tmDga)
MERGE (fCoreHot)-[:USES_TEST]->(tmInfrared)
MERGE (fWindingDeform)-[:USES_TEST]->(tmFra)
MERGE (fTurnShort)-[:USES_TEST]->(tmDc)
MERGE (fTurnShort)-[:USES_TEST]->(tmDga)
MERGE (fWindingAging)-[:USES_TEST]->(tmInsRes)
MERGE (fBushingWet)-[:USES_TEST]->(tmDielectric)
MERGE (fBushingWet)-[:USES_TEST]->(tmInsRes)
MERGE (fBushingPd)-[:USES_TEST]->(tmInfrared)
MERGE (fPaperAging)-[:USES_TEST]->(tmOilTest)
MERGE (fPaperAging)-[:USES_TEST]->(tmInsulation)
MERGE (fOilBad)-[:USES_TEST]->(tmOilQuality)
MERGE (fCoolingAbnormal)-[:USES_TEST]->(tmInfrared)
MERGE (fOverheat)-[:USES_TEST]->(tmDga)
MERGE (fBadContact)-[:USES_TEST]->(tmDc)
MERGE (fMechanicalStuck)-[:USES_TEST]->(tmAction)
MERGE (fTapHot)-[:USES_TEST]->(tmOilQuality)
MERGE (fTapHot)-[:USES_TEST]->(tmHood)
;

// --- 故障到检修措施 ---
MATCH (fCoreGround:Fault {name: '铁芯多点接地'})
MATCH (fCoreHot:Fault {name: '铁芯局部过热'})
MATCH (fWindingDeform:Fault {name: '绕组变形'})
MATCH (fTurnShort:Fault {name: '匝间短路'})
MATCH (fWindingAging:Fault {name: '绕组绝缘老化'})
MATCH (fBushingWet:Fault {name: '套管绝缘受潮'})
MATCH (fBushingPd:Fault {name: '套管局部放电'})
MATCH (fPaperAging:Fault {name: '油纸绝缘老化'})
MATCH (fOilBad:Fault {name: '油质劣化'})
MATCH (fCoolingAbnormal:Fault {name: '冷却系统异常'})
MATCH (fOverheat:Fault {name: '过热故障'})
MATCH (fBadContact:Fault {name: '接触不良'})
MATCH (fMechanicalStuck:Fault {name: '机械卡涩'})
MATCH (fTapHot:Fault {name: '分接开关过热'})
MATCH (fLeadHot:Fault {name: '引线接头过热'})
MATCH (mtClamp:Maintenance {name: '排查夹件绝缘'})
MATCH (mtCooling:Maintenance {name: '检查负荷与冷却系统'})
MATCH (mtOutage:Maintenance {name: '停电检查'})
MATCH (mtWinding:Maintenance {name: '更换绕组评估'})
MATCH (mtBushing:Maintenance {name: '套管更换评估'})
MATCH (mtFilterOil:Maintenance {name: '滤油处理'})
MATCH (mtDrying:Maintenance {name: '真空干燥'})
MATCH (mtRadiator:Maintenance {name: '清洁或更换散热器'})
MATCH (mtTap:Maintenance {name: '检修分接开关触头'})
MATCH (mtPumpFan:Maintenance {name: '更换故障风机或油泵'})
MATCH (mtLead:Maintenance {name: '紧固或更换引线接头'})
MERGE (fCoreGround)-[:RECOMMENDS]->(mtClamp)
MERGE (fCoreHot)-[:RECOMMENDS]->(mtClamp)
MERGE (fCoreHot)-[:RECOMMENDS]->(mtOutage)
MERGE (fWindingDeform)-[:RECOMMENDS]->(mtOutage)
MERGE (fTurnShort)-[:RECOMMENDS]->(mtWinding)
MERGE (fWindingAging)-[:RECOMMENDS]->(mtWinding)
MERGE (fBushingWet)-[:RECOMMENDS]->(mtDrying)
MERGE (fBushingWet)-[:RECOMMENDS]->(mtBushing)
MERGE (fBushingPd)-[:RECOMMENDS]->(mtOutage)
MERGE (fBushingPd)-[:RECOMMENDS]->(mtBushing)
MERGE (fPaperAging)-[:RECOMMENDS]->(mtFilterOil)
MERGE (fOilBad)-[:RECOMMENDS]->(mtFilterOil)
MERGE (fOilBad)-[:RECOMMENDS]->(mtDrying)
MERGE (fCoolingAbnormal)-[:RECOMMENDS]->(mtCooling)
MERGE (fCoolingAbnormal)-[:RECOMMENDS]->(mtPumpFan)
MERGE (fCoolingAbnormal)-[:RECOMMENDS]->(mtRadiator)
MERGE (fOverheat)-[:RECOMMENDS]->(mtCooling)
MERGE (fOverheat)-[:RECOMMENDS]->(mtOutage)
MERGE (fBadContact)-[:RECOMMENDS]->(mtTap)
MERGE (fMechanicalStuck)-[:RECOMMENDS]->(mtTap)
MERGE (fTapHot)-[:RECOMMENDS]->(mtTap)
MERGE (fLeadHot)-[:RECOMMENDS]->(mtLead)
;
