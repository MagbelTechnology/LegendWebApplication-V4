package com.magbel.legend.servlet;

import java.io.*;
import java.sql.Timestamp;
import java.text.SimpleDateFormat;
import java.util.*;

import javax.servlet.*;
import javax.servlet.http.*;

import org.apache.poi.hssf.usermodel.*;
import org.json.JSONObject;

import com.magbel.legend.bus.ApprovalRecords;
import com.magbel.legend.bus.Report;
import com.magbel.util.DatetimeFormat;

public class DepreciationBulkPosting extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private static final String PROPERTY_PATH =
            System.getProperty("legend.config.path", "/opt/legend/config/LegendPlus.properties");

    @Override
    protected void doPost(HttpServletRequest request,
                          HttpServletResponse response)
            throws ServletException, IOException {

        ApprovalRecords records = new ApprovalRecords();
        DatetimeFormat dateFormat = new DatetimeFormat();
        Report report = new Report();

        String userId = (String) request.getSession().getAttribute("CurrentUser");
        String userClass = (String) request.getSession().getAttribute("UserClass");

        if (userId == null) {
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED);
            return;
        }

        if (userClass == null || "NULL".equalsIgnoreCase(userClass)) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }

        Properties prop = loadProperties();

        String batchApiUrl = prop.getProperty("BatchApiUrl", "");
        String bank = prop.getProperty("bank", "");

        String batchNo = "";
        if (!batchApiUrl.isEmpty()) {
            try {
                String status = ng.com.magbel.token.ZenithTokenClass.tokenValidation();
                JSONObject json = new JSONObject(status);
                batchNo = json.optString("batchId", "");
            } catch (Exception e) {
                log("Token validation failed", e);
            }
        }

        try {

            String branchId = request.getParameter("branch_id");

            if (branchId == null || branchId.isEmpty()) {
                branchId = records.getCodeName(
                        "SELECT BRANCH FROM am_gb_User WHERE USER_ID = ?",
                        userId
                );
            }

            String branchCode = records.getCodeName(
                    "SELECT BRANCH_CODE FROM am_ad_branch WHERE BRANCH_ID = ?",
                    branchId
            );

            String processingDate = records.getCodeName(
                    "SELECT processing_date FROM am_gb_company"
            );

            String narration = buildNarration(processingDate);

            String colQuery = records.getCodeName(
                    "SELECT PREFIX FROM ACCOUNT_GLPREFIX_PARAM WHERE THIRDPARTY = ? AND TYPE = 'DEPRECIATIONCSV'",
                    bank
            );

            List<?> list = report.getDepreciationPostingRecords(colQuery, narration);

            if (list == null || list.isEmpty()) {
                response.sendError(HttpServletResponse.SC_NO_CONTENT);
                return;
            }

            exportToExcel(response, list, branchCode, batchNo);

        } catch (Exception e) {
            throw new ServletException("Depreciation Export Failed", e);
        }
    }

    private Properties loadProperties() throws IOException {

        Properties prop = new Properties();

        try (InputStream input = new FileInputStream(PROPERTY_PATH)) {
            prop.load(input);
        }

        return prop;
    }

    private void exportToExcel(HttpServletResponse response,
                               List<?> list,
                               String branchCode,
                               String batchNo) throws IOException {

        response.setContentType("application/vnd.ms-excel");
        response.setHeader("Content-Disposition",
                "attachment; filename=DE_UPLOAD_" + branchCode + ".xls");

        try (HSSFWorkbook workbook = new HSSFWorkbook();
             OutputStream stream = response.getOutputStream()) {

            HSSFSheet sheet = workbook.createSheet("Depreciation Export");
            createHeader(sheet);

            int rowIndex = 1;

            for (Object obj : list) {
                com.magbel.legend.vao.newAssetTransaction trans =
                        (com.magbel.legend.vao.newAssetTransaction) obj;

                HSSFRow row = sheet.createRow(rowIndex++);

                row.createCell(0).setCellValue(trans.getVendorAC());
                row.createCell(1).setCellValue(trans.getBarCode());
                row.createCell(2).setCellValue(trans.getCostPrice());
                row.createCell(3).setCellValue(trans.getDescription());
                row.createCell(4).setCellValue(trans.getAssetId());
            }

            workbook.write(stream);
        }
    }

    private void createHeader(HSSFSheet sheet) {
        HSSFRow header = sheet.createRow(0);

        header.createCell(0).setCellValue("Account No.");
        header.createCell(1).setCellValue("DR/CR");
        header.createCell(2).setCellValue("Amount");
        header.createCell(3).setCellValue("Description");
        header.createCell(4).setCellValue("Asset Id");
    }

    private String buildNarration(String processingDate) {
        return "DEPRECIATION FOR THE MONTH OF " + processingDate;
    }

    @Override
    protected void doGet(HttpServletRequest request,
                         HttpServletResponse response)
            throws ServletException, IOException {
        doPost(request, response);
    }
}