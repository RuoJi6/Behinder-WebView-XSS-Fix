/*
 * Decompiled with CFR 0.152.
 */
package net.rebeyond.behinder.ui.controller;

import com.sun.org.apache.xerces.internal.impl.dv.util.Base64;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import javafx.application.Platform;
import javafx.beans.value.ChangeListener;
import javafx.beans.value.ObservableValue;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.GridPane;
import javafx.scene.paint.Color;
import javafx.scene.web.WebEngine;
import javafx.scene.web.WebView;
import net.rebeyond.behinder.core.Constants;
import net.rebeyond.behinder.core.ShellService;
import net.rebeyond.behinder.dao.ShellManager;
import net.rebeyond.behinder.ui.controller.CmdViewController;
import net.rebeyond.behinder.ui.controller.DatabaseViewController;
import net.rebeyond.behinder.ui.controller.FileManagerViewController;
import net.rebeyond.behinder.ui.controller.MemoViewController;
import net.rebeyond.behinder.ui.controller.PluginViewController;
import net.rebeyond.behinder.ui.controller.RealCmdViewController;
import net.rebeyond.behinder.ui.controller.ReverseViewController;
import net.rebeyond.behinder.ui.controller.TunnelViewController;
import net.rebeyond.behinder.ui.controller.UpdateInfoViewController;
import net.rebeyond.behinder.ui.controller.UserCodeViewController;
import net.rebeyond.behinder.utils.Utils;
import org.json.JSONObject;

public class MainWindowController {
    @FXML
    private GridPane mainGridPane;
    @FXML
    private TabPane mainTabPane;
    @FXML
    private WebView basicInfoView;
    @FXML
    private TextField urlText;
    @FXML
    private Label statusLabel;
    @FXML
    private Label connStatusLabel;
    @FXML
    private Label versionLabel;
    @FXML
    private TextArea sourceCodeTextArea;
    @FXML
    private TextArea sourceResultArea;
    @FXML
    private Button runCodeBtn;
    @FXML
    private Tab realCmdTab;
    private JSONObject shellEntity;
    private ShellService currentShellService;
    private ShellManager shellManager;
    @FXML
    private AnchorPane pluginView;
    @FXML
    private PluginViewController pluginViewController;
    @FXML
    private FileManagerViewController fileManagerViewController;
    @FXML
    private ReverseViewController reverseViewController;
    @FXML
    private DatabaseViewController databaseViewController;
    @FXML
    private CmdViewController cmdViewController;
    @FXML
    private RealCmdViewController realCmdViewController;
    @FXML
    private TunnelViewController tunnelViewController;
    @FXML
    private UpdateInfoViewController updateInfoViewController;
    @FXML
    private UserCodeViewController userCodeViewController;
    @FXML
    private MemoViewController memoViewController;
    private Map<String, String> basicInfoMap = new HashMap<String, String>();
    private List<Thread> workList = new ArrayList<Thread>();

    public void initialize() {
        this.initControls();
    }

    public List<Thread> getWorkList() {
        return this.workList;
    }

    private void initControls() {
        this.statusLabel.textProperty().addListener(new ChangeListener<String>(){

            @Override
            public void changed(ObservableValue<? extends String> ov, String t2, String t1) {
                MainWindowController.this.statusLabel.setTooltip(new Tooltip(t1));
            }
        });
        this.versionLabel.setText(String.format(this.versionLabel.getText(), Constants.VERSION));
        this.urlText.textProperty().addListener((observable, oldValue, newValue) -> {
            try {
                this.statusLabel.setText("\u6b63\u5728\u83b7\u53d6\u57fa\u672c\u4fe1\u606f\uff0c\u8bf7\u7a0d\u540e\u2026\u2026");
                this.connStatusLabel.setText("\u6b63\u5728\u8fde\u63a5");
                final WebEngine webengine = this.basicInfoView.getEngine();
                Runnable runner = () -> {
                    try {
                        this.doConnect();
                        int randStringLength = new SecureRandom().nextInt(3000);
                        String randString = Utils.getRandomString(randStringLength);
                        JSONObject basicInfoObj = new JSONObject(this.currentShellService.getBasicInfo(randString));
                        final String basicInfoStr = new String(Base64.decode(basicInfoObj.getString("basicInfo")), "UTF-8");
                        String driveList = new String(Base64.decode(basicInfoObj.getString("driveList")), "UTF-8").replace(":\\", ":/");
                        String currentPath = new String(Base64.decode(basicInfoObj.getString("currentPath")), "UTF-8");
                        String osInfo = new String(Base64.decode(basicInfoObj.getString("osInfo")), "UTF-8").toLowerCase();
                        String arch = new String(Base64.decode(basicInfoObj.getString("arch")), "UTF-8").toLowerCase();
                        this.basicInfoMap.put("basicInfo", basicInfoStr);
                        this.basicInfoMap.put("driveList", driveList);
                        this.basicInfoMap.put("currentPath", Utils.formatPath(currentPath));
                        this.basicInfoMap.put("workPath", Utils.formatPath(currentPath));
                        this.basicInfoMap.put("osInfo", osInfo.replace("winnt", "windows"));
                        this.basicInfoMap.put("arch", arch);
                        this.shellManager.updateOsInfo(this.shellEntity.getInt("id"), osInfo);
                        Platform.runLater(new Runnable(){

                            @Override
                            public void run() {
                                String string = basicInfoStr;
                                WebEngine webEngine = webengine;
                                string = string == null ? "" : string.replaceAll("<[^>]*>", "");
                                webEngine.loadContent(string);
                                Object var4_3 = null;
                                try {
                                    MainWindowController.this.cmdViewController.init(MainWindowController.this.currentShellService, MainWindowController.this.workList, MainWindowController.this.statusLabel, MainWindowController.this.basicInfoMap);
                                    MainWindowController.this.realCmdViewController.init(MainWindowController.this.currentShellService, MainWindowController.this.workList, MainWindowController.this.statusLabel, MainWindowController.this.basicInfoMap);
                                    MainWindowController.this.pluginViewController.init(MainWindowController.this.currentShellService, MainWindowController.this.workList, MainWindowController.this.statusLabel, MainWindowController.this.shellManager);
                                    MainWindowController.this.fileManagerViewController.init(MainWindowController.this.currentShellService, MainWindowController.this.workList, MainWindowController.this.statusLabel, MainWindowController.this.basicInfoMap);
                                    MainWindowController.this.reverseViewController.init(MainWindowController.this.currentShellService, MainWindowController.this.workList, MainWindowController.this.statusLabel, MainWindowController.this.basicInfoMap);
                                    MainWindowController.this.databaseViewController.init(MainWindowController.this.currentShellService, MainWindowController.this.workList, MainWindowController.this.statusLabel);
                                    MainWindowController.this.tunnelViewController.init(MainWindowController.this.currentShellService, MainWindowController.this.workList, MainWindowController.this.statusLabel, MainWindowController.this.basicInfoMap);
                                    MainWindowController.this.updateInfoViewController.init(MainWindowController.this.currentShellService, MainWindowController.this.workList, MainWindowController.this.statusLabel);
                                    MainWindowController.this.userCodeViewController.init(MainWindowController.this.currentShellService, MainWindowController.this.workList, MainWindowController.this.statusLabel);
                                    MainWindowController.this.memoViewController.init(MainWindowController.this.currentShellService, MainWindowController.this.workList, MainWindowController.this.statusLabel, MainWindowController.this.shellManager);
                                }
                                catch (Exception exception) {
                                    // empty catch block
                                }
                                MainWindowController.this.connStatusLabel.setText("\u5df2\u8fde\u63a5");
                                MainWindowController.this.connStatusLabel.setTextFill(Color.BLUE);
                                MainWindowController.this.statusLabel.setText("[OK]\u8fde\u63a5\u6210\u529f\uff0c\u57fa\u672c\u4fe1\u606f\u83b7\u53d6\u5b8c\u6210\u3002");
                            }
                        });
                        this.shellManager.setShellStatus(this.shellEntity.getInt("id"), Constants.SHELL_STATUS_ALIVE);
                        Runnable worker = new Runnable(){

                            @Override
                            public void run() {
                                try {
                                    while (true) {
                                        Thread.sleep((new Random().nextInt(5) + 5) * 60 * 1000);
                                        int randomStringLength = new SecureRandom().nextInt(3000);
                                        MainWindowController.this.currentShellService.echo(Utils.getRandomString(randomStringLength));
                                    }
                                }
                                catch (Exception e) {
                                    if (e instanceof InterruptedException) {
                                        return;
                                    }
                                    Platform.runLater(() -> Utils.showErrorMessage("\u63d0\u793a", "\u7531\u4e8e\u60a8\u957f\u65f6\u95f4\u672a\u64cd\u4f5c\uff0c\u5f53\u524d\u8fde\u63a5\u4f1a\u8bdd\u5df2\u8d85\u65f6\uff0c\u8bf7\u91cd\u65b0\u6253\u5f00\u8be5\u7f51\u7ad9\u3002"));
                                    return;
                                }
                            }
                        };
                        Thread keepAliveWorker = new Thread(worker);
                        keepAliveWorker.start();
                        this.workList.add(keepAliveWorker);
                    }
                    catch (Exception e) {
                        Platform.runLater(new Runnable(){

                            @Override
                            public void run() {
                                MainWindowController.this.connStatusLabel.setText("\u8fde\u63a5\u5931\u8d25");
                                MainWindowController.this.connStatusLabel.setTextFill(Color.RED);
                                MainWindowController.this.statusLabel.setText("[ERROR]\u8fde\u63a5\u5931\u8d25\uff1a" + e.getClass().getName() + ":" + e.getMessage());
                                try {
                                    MainWindowController.this.shellManager.setShellStatus(MainWindowController.this.shellEntity.getInt("id"), Constants.SHELL_STATUS_DEAD);
                                }
                                catch (Exception exception) {
                                    // empty catch block
                                }
                            }
                        });
                    }
                };
                Thread workThrad = new Thread(runner);
                this.workList.add(workThrad);
                workThrad.start();
            }
            catch (Exception exception) {
                // empty catch block
            }
        });
        this.mainTabPane.getSelectionModel().selectedItemProperty().addListener(new ChangeListener<Tab>(){

            @Override
            public void changed(ObservableValue<? extends Tab> observable, Tab oldTab, Tab newTab) {
                String tabId;
                switch (tabId = newTab.getId()) {
                    case "cmdTab": {
                        break;
                    }
                }
            }
        });
    }

    private void doConnect() throws Exception {
        boolean connectResult = this.currentShellService.doConnect();
    }

    public void init(JSONObject shellEntity, ShellManager shellManager, Map<String, Object> currentProxy) throws Exception {
        this.shellEntity = shellEntity;
        this.shellManager = shellManager;
        this.currentShellService = new ShellService(shellEntity);
        ShellService.setProxy(currentProxy);
        this.urlText.setText(shellEntity.getString("url"));
        this.initTabs();
    }

    private void initTabs() {
        if (this.shellEntity.getString("type").equals("asp")) {
            for (Tab tab : this.mainTabPane.getTabs()) {
                if (!tab.getId().equals("realCmdTab") && !tab.getId().equals("tunnelTab") && !tab.getId().equals("reverseTab")) continue;
                tab.setDisable(true);
            }
        }
    }
}

