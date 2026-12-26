package zuk.sast.spring.controller.service.tushareStockImpl

import org.apache.commons.lang3.StringUtils
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.stereotype.Service
import zuk.sast.spring.controller.{TushareStockAnalysisForAIController, TushareStockControllerDTO}
import zuk.tu_share.dto.TsStock
import zuk.tu_share.utils.{Dataset_all_stocks_csv_file, Dataset_concept_dir, Dataset_top_Inst_dir, IncreateDecreateRateDescUtil}

import java.util
import scala.jdk.CollectionConverters.*

object TushareStock_My_Impl {
  val my = "my"
  val my_desc = "我的"
}

@Service
class TushareStock_My_Impl extends ITushareStockService {

  @Autowired
  var tushareStockAnalysisForAIController: TushareStockAnalysisForAIController = null

  override def getType(): String = TushareStock_My_Impl.my

  override def getStocks(dto: QuerTushareStockDto = null): util.List[TushareStockControllerDTO] = {

    //购买的股票
    val buySet = super.getAllBuy()
    //关注的股票
    val attentionSet = super.getAllAttention()
    val sets = buySet ++ attentionSet

    val tsStockList = sets.toList.map(e => {
        Dataset_all_stocks_csv_file.getTsStock(e)
      })
      .map(e => {
        val dto = new TushareStockControllerDTO
        dto.selectModel = "我的"
        dto.stockCode = e.ts_code
        dto.name = e.name


        //todo 区分股票类型
        val tsStock = new TsStock(dto.stockCode)
        val boardName = tsStock.getBoardName(dto.stockCode)
        dto.name = s"${dto.name}【${boardName}】" //所属主板、创业板、科创、北交
        

        //todo 计算改股票在各模型中出现的次数
        val str = TushareStock_module_Impl.modelTestbackResultMap.asScala.map(tp2 => {
          val times = tp2._2.filter(modTestbackRes=>modTestbackRes.stockCode.equals(e.ts_code)).size
          if(times == 0){
            ""
          }
          else {
            s"${tp2._1}(${times}次)"  
          }
        }).filter(StringUtils.isNotBlank(_)).mkString(";").replaceAll("_MODEL", "")
        if(StringUtils.isNotBlank(str)){
          dto.descList.add(s"${str}")
        }

        //当前股票活跃度
        dto.descList.add(super.calStockActive(dto.stockCode))

        //AI分析结果
        val aiRes = tushareStockAnalysisForAIController.getResult(dto.stockCode)
        if(StringUtils.isNotBlank(aiRes)){
          dto.analysisForAI = aiRes
        }

        //龙虎榜
        dto.topInstitutions = Dataset_top_Inst_dir.existTopInst(dto.stockCode)

        val optionTp3 = IncreateDecreateRateDescUtil.getDescription(dto.stockCode)
        dto.remark = optionTp3.get._4

        dto.concept = Dataset_concept_dir.getConcept(dto.stockCode)
        dto.eastmoneyURL = e.eastmoneyURL
        dto.conceptURL = e.conceptURL
        dto.zjlxURL = e.zjlxURL
        if (attentionSet.contains(dto.stockCode)) {
          dto.attention = "已关注"
        }
        if (buySet.contains(dto.stockCode)) {
          dto.buy = "已购买"
        }
        dto
      }).sortBy(e => (e.buy, e.stockCode)).reverse.asJava

    tsStockList

  }

}
