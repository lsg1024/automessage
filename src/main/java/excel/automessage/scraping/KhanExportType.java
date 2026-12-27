package excel.automessage.scraping;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.time.LocalDate;
import java.util.List;

@Getter
@RequiredArgsConstructor
public enum KhanExportType {

    SALE("판매관리", "판매관리.xls", "todayMessageFile",
            List.of("일자", "거래처", "구분", "모델"),
            "/sale/excel_save.htm?myquery=select%2Bsale.%252A%2B%252C%2528sale.cost%252Bsale.stone_cost%2529%2Bas%2Beach_co"
                    + "st%2B%252CSUBSTRING%2528sale.change_date%252C1%252C10%2529%2Bas%2Bchange_date%2B%2B%252Csale_static.sale_no%2B"
                    + "as%2B%2Bhead_sale_no%2B%2B%2B%2B%252Csale_static.customer%2B%2B%2B%2B%252Csale_static.sale_type%2B%2B%2B%2B%25"
                    + "2Csale_static.date%2B%2B%2B%2B%252Csale_static.store%2B%2B%2B%2B%252Csale_static.sise_pre%2B%2B%2B%2B%252Csale"
                    + "_static.sise_post%2B%2B%2B%2B%252Csale_static.vat%2B%2B%2B%2B%252Csale_static.haeri%2B%2B%2B%2B%252Csale_stati"
                    + "c.dc_level%2B%2B%2B%2B%252Csale_static.history%2B%2B%2B%2Bfrom%2Bsale_static%2B%2B%2BLEFT%2BJOIN%2Bsale%2BON%2"
                    + "Bsale_static.sale_no%253Dsale.sale_no%2Bwhere%2B%2B%2B%2528sale_static.date%2Bbetween%2B%2527{date}%2527%2Band"
                    + "%2B%2B%2527{date}%2527%2529%2B%2Band%2Bsale.no%2521%253D%2527%2527%2B%2Band%2Bsale_static.action%2521%253D%252"
                    + "7%25EC%2582%25AD%25EC%25A0%259C%2527%2Band%2Bsale.action%2521%253D%2527%25EC%2582%25AD%25EC%25A0%259C%2527%2B%"
                    + "2Band%2Bsale.s_type%253D%2527%25ED%258C%2590%25EB%25A7%25A4%2527%2B%2B%2B%2Border%2Bby%2Bsale_static.date%2Bde"
                    + "sc%252C%2Bsale_static.sale_no%2Bdesc%252Csale.no%2B%2Blimit%2B30%252C30&file_name=%ED%8C%90%EB%A7%A4%EA%B4%80%"
                    + "EB%A6%AC.xls&lst_num="),

    ORDER("주문리스트", "주문리스트.xls", "todayOrderFile",
            List.of("접수번호", "제조사", "접수일"),
            "/orders/excel_save.htm?myquery=select%2Borders.%252A%252C%2B%2Bproduct.photo%2Bas%2Bphoto%252Cproduct.seller_n"
                    + "o%252Cproduct.no%2Bas%2Bphoto_no%2B%2Bfrom%2Borders%2B%2B%2BLEFT%2BJOIN%2Bproduct%2BON%2Borders.model%253Dprod"
                    + "uct.model%2Bwhere%2B%2B%2Borders.action%2521%253D%2527%25EC%2582%25AD%25EC%25A0%259C%2527%2Band%2Borders.order"
                    + "_type%253D%2527%25EC%25A3%25BC%25EB%25AC%25B8%2527%2B%2Band%2B%2B%2528orders.order_date%2Bbetween%2B%2527{date"
                    + "}%2527%2Band%2B%2B%2527{date}%2527%2529%2B%2Band%2Borders.order_type%253D%2527%25EC%25A3%25BC%25EB%25AC%25B8%2"
                    + "527%2B%2B%2B%2Border%2Bby%2Borders.order_date%252Corders.order_no%2Bdesc%2B%2Blimit%2B0%252C20&file_name=%EC%A"
                    + "3%BC%EB%AC%B8%EB%A6%AC%EC%8A%A4%ED%8A%B8.xls&lst_num="),

    REPAIR("수리리스트", "수리리스트.xls", "todayRepairFile",
            List.of("접수번호", "제조사", "접수일"),
            "/orders/excel_save.htm?myquery=select%2Borders.%252A%252C%2B%2Bproduct.photo%2Bas%2Bphoto%252Cproduc"
                    + "t.seller_no%252Cproduct.no%2Bas%2Bphoto_no%2B%2Bfrom%2Borders%2B%2B%2BLEFT%2BJOIN%2Bproduct%2BON%2Bo"
                    + "rders.model%253Dproduct.model%2Bwhere%2B%2B%2Borders.action%2521%253D%2527%25EC%2582%25AD%25EC%25A0%"
                    + "259C%2527%2Band%2Borders.order_type%253D%2527%25EC%2588%2598%25EB%25A6%25AC%2527%2B%2Band%2B%2B%2528"
                    + "orders.order_date%2Bbetween%2B%2527{date}%2527%2Band%2B%2B%2527{date}%2527%2529%2B%2Band%2Borders.or"
                    + "der_type%253D%2527%25EC%2588%2598%25EB%25A6%25AC%2527%2B%2B%2B%2Border%2Bby%2Borders.order_date%252C"
                    + "orders.order_no%2Bdesc%2B%2Blimit%2B0%252C20&file_name=%EC%88%98%EB%A6%AC%EB%A6%AC%EC%8A%A4%ED%8A%B8"
                    + ".xls&lst_num=");

    private final String label;
    private final String fileName;
    private final String statusKey;
    private final List<String> requiredHeaders;
    private final String pathTemplate;

    public String pathFor(LocalDate date) {
        return pathTemplate.replace("{date}", date.toString());
    }
}
