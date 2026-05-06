/*
 * Decompiled with CFR 0.152.
 */
package net.rebeyond.behinder.ui.controller;

import de.jensd.fx.glyphs.fontawesome.FontAwesomeIcon;
import de.jensd.fx.glyphs.fontawesome.FontAwesomeIconView;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import javafx.application.Platform;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.value.ChangeListener;
import javafx.beans.value.ObservableValue;
import javafx.fxml.FXML;
import javafx.geometry.Orientation;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.Separator;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.web.WebEngine;
import javafx.scene.web.WebView;
import javafx.stage.Window;
import net.rebeyond.behinder.core.Constants;
import net.rebeyond.behinder.core.IShellService;
import net.rebeyond.behinder.core.ShellService;
import net.rebeyond.behinder.dao.ShellManager;
import net.rebeyond.behinder.entity.BShell;
import net.rebeyond.behinder.entity.DecryptException;
import net.rebeyond.behinder.service.OfflineService;
import net.rebeyond.behinder.service.PluginService;
import net.rebeyond.behinder.service.Task;
import net.rebeyond.behinder.ui.controller.CmdViewController;
import net.rebeyond.behinder.ui.controller.DatabaseViewController;
import net.rebeyond.behinder.ui.controller.FileManagerViewController;
import net.rebeyond.behinder.ui.controller.MemoViewController;
import net.rebeyond.behinder.ui.controller.ParallelViewController;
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
    private Label authorLabel;
    @FXML
    private TextArea sourceCodeTextArea;
    @FXML
    private TextArea sourceResultArea;
    @FXML
    private Button runCodeBtn;
    @FXML
    private Tab realCmdTab;
    private JSONObject shellEntity;
    private JSONObject effectShellEntity;
    private IShellService currentShellService;
    private PluginService pluginService;
    private ShellManager shellManager;
    private boolean offline;
    @FXML
    private AnchorPane pluginView;
    @FXML
    private PluginViewController pluginViewController;
    @FXML
    private FileManagerViewController fileManagerViewController;
    @FXML
    private ParallelViewController parallelViewController;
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
    private List<Task> taskList = new ArrayList<Task>();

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
        int labelCount = ((GridPane)this.statusLabel.getParent()).getChildren().size();
        if (labelCount > 1) {
            Label taskCenterLabel = (Label)((HBox)((GridPane)this.statusLabel.getParent()).getChildren().get(1)).getChildren().get(0);
            taskCenterLabel.setOnMouseClicked(event -> this.showTaskCenter());
        }
        if (this.versionLabel != null) {
            this.versionLabel.setText(String.format(this.versionLabel.getText(), Constants.VERSION));
        }
        this.authorLabel.setText(Constants.AUTHOR);
        String TIP_FOR_VERSION = "\u4fdd\u7559\u7248\u6743\u662f\u5bf9\u539f\u521b\u57fa\u672c\u7684\u5c0a\u91cd\uff1a\uff09";
        this.urlText.textProperty().addListener((observable2, oldValue, newValue) -> {
            try {
                this.statusLabel.setText("\u6b63\u5728\u83b7\u53d6\u57fa\u672c\u4fe1\u606f\uff0c\u8bf7\u7a0d\u540e\u2026\u2026");
                this.connStatusLabel.setText("\u6b63\u5728\u8fde\u63a5");
                final WebEngine webengine = this.basicInfoView.getEngine();
                webengine.setJavaScriptEnabled(false);
                Runnable runner = () -> {
                    try {
                        JSONObject basicInfoObj;
                        this.doConnect();
                        int randStringLength = new SecureRandom().nextInt(3000);
                        String randString = Utils.getRandomString(randStringLength);
                        try {
                            basicInfoObj = this.currentShellService.getBasicInfo(randString);
                        }
                        catch (Exception e) {
                            this.currentShellService.setCompareMode(Constants.COMPARE_MODE_BYTES);
                            basicInfoObj = this.currentShellService.getBasicInfo(randString);
                        }
                        if (basicInfoObj.has("msg")) {
                            basicInfoObj = new JSONObject(basicInfoObj.getString("msg"));
                        }
                        final String basicInfoStr = new String(Base64.getDecoder().decode(basicInfoObj.getString("basicInfo")), "UTF-8");
                        String driveList = new String(Base64.getDecoder().decode(basicInfoObj.getString("driveList")), "UTF-8").replace(":\\", ":/");
                        String currentPath = new String(Base64.getDecoder().decode(basicInfoObj.getString("currentPath")), "UTF-8");
                        String osInfo = new String(Base64.getDecoder().decode(basicInfoObj.getString("osInfo")), "UTF-8").toLowerCase();
                        String arch = new String(Base64.getDecoder().decode(basicInfoObj.getString("arch")), "UTF-8").toLowerCase();
                        String localIp = new String(Base64.getDecoder().decode(basicInfoObj.optString("localIp", "")), "UTF-8").toLowerCase();
                        this.basicInfoMap.put("basicInfo", basicInfoStr);
                        this.basicInfoMap.put("driveList", driveList);
                        this.basicInfoMap.put("currentPath", Utils.formatPath(currentPath));
                        this.basicInfoMap.put("workPath", Utils.formatPath(currentPath));
                        this.basicInfoMap.put("osInfo", osInfo.replace("winnt", "windows"));
                        this.basicInfoMap.put("arch", arch);
                        this.basicInfoMap.put("localIp", localIp);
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
                                    MainWindowController.this.pluginViewController.init(MainWindowController.this.currentShellService, MainWindowController.this.pluginService, MainWindowController.this.workList, MainWindowController.this.taskList, MainWindowController.this.statusLabel, MainWindowController.this.shellManager, MainWindowController.this.basicInfoMap);
                                    MainWindowController.this.fileManagerViewController.init(MainWindowController.this.currentShellService, MainWindowController.this.workList, MainWindowController.this.statusLabel, MainWindowController.this.basicInfoMap);
                                    MainWindowController.this.parallelViewController.init(MainWindowController.this.currentShellService, MainWindowController.this.pluginViewController, MainWindowController.this.pluginService, MainWindowController.this.workList, MainWindowController.this.taskList, MainWindowController.this.statusLabel, MainWindowController.this.shellManager, MainWindowController.this.basicInfoMap);
                                    MainWindowController.this.reverseViewController.init(MainWindowController.this.currentShellService, MainWindowController.this.workList, MainWindowController.this.statusLabel, MainWindowController.this.basicInfoMap);
                                    MainWindowController.this.databaseViewController.init(MainWindowController.this.currentShellService, MainWindowController.this.workList, MainWindowController.this.statusLabel, MainWindowController.this.shellManager);
                                    MainWindowController.this.tunnelViewController.init(MainWindowController.this.currentShellService, MainWindowController.this.workList, MainWindowController.this.statusLabel, MainWindowController.this.basicInfoMap);
                                    MainWindowController.this.updateInfoViewController.init(MainWindowController.this.currentShellService, MainWindowController.this.workList, MainWindowController.this.statusLabel);
                                    MainWindowController.this.userCodeViewController.init(MainWindowController.this.currentShellService, MainWindowController.this.workList, MainWindowController.this.statusLabel);
                                    MainWindowController.this.memoViewController.init(MainWindowController.this.currentShellService, MainWindowController.this.workList, MainWindowController.this.statusLabel, MainWindowController.this.shellManager);
                                }
                                catch (Exception e) {
                                    e.printStackTrace();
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
                    catch (DecryptException decryptException) {
                        Platform.runLater(() -> {
                            this.connStatusLabel.setText("\u8fde\u63a5\u5931\u8d25");
                            this.connStatusLabel.setTextFill(Color.RED);
                            this.statusLabel.setText(decryptException.getMessage());
                            Hyperlink detailLink = new Hyperlink("\u70b9\u51fb\u67e5\u770b\u54cd\u5e94\u8be6\u60c5");
                            detailLink.setOnMouseClicked(event -> Utils.showErrorMessage("\u54cd\u5e94\u5185\u5bb9", decryptException.getResponseBody()));
                            Separator separator = new Separator();
                            separator.setOrientation(Orientation.VERTICAL);
                            separator.setPrefHeight(20.0);
                            HBox statusContainer = (HBox)((GridPane)this.statusLabel.getParent()).getChildren().get(1);
                            statusContainer.getChildren().add(0, separator);
                            statusContainer.getChildren().add(0, detailLink);
                        });
                        try {
                            this.shellManager.setShellStatus(this.shellEntity.getInt("id"), Constants.SHELL_STATUS_DEAD);
                        }
                        catch (Exception exception) {}
                    }
                    catch (Exception e) {
                        e.printStackTrace();
                        Platform.runLater(() -> {
                            this.connStatusLabel.setText("\u8fde\u63a5\u5931\u8d25");
                            this.connStatusLabel.setTextFill(Color.RED);
                            this.statusLabel.setText("[ERROR]\u8fde\u63a5\u5931\u8d25\uff1a" + e.getClass().getName() + ":" + e.getMessage());
                        });
                        try {
                            this.shellManager.setShellStatus(this.shellEntity.getInt("id"), Constants.SHELL_STATUS_DEAD);
                        }
                        catch (Exception exception) {
                            // empty catch block
                        }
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
            public void changed(ObservableValue<? extends Tab> observable2, Tab oldTab, Tab newTab) {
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

    public void init(JSONObject shellEntity, ShellManager shellManager, Map<String, Object> currentProxy, boolean offline) throws Exception {
        this.shellEntity = shellEntity;
        this.effectShellEntity = shellEntity;
        this.shellManager = shellManager;
        this.offline = offline;
        this.currentShellService = offline ? new OfflineService(shellEntity) : new ShellService(shellEntity);
        this.pluginService = new PluginService(this.currentShellService, shellEntity, this.workList);
        this.currentShellService.setProxy(currentProxy);
        this.urlText.setText(shellEntity.getString("url"));
        this.initTabs();
    }

    public void init(JSONObject shellEntity, BShell bShell, ShellManager shellManager, Map<String, Object> currentProxy, List<Map<String, Object>> childList) throws Exception {
        this.shellEntity = shellEntity;
        this.effectShellEntity = (JSONObject)((Map)Utils.getLastOfList(childList)).get("childShellEntity");
        this.shellManager = shellManager;
        this.currentShellService = new ShellService(shellEntity, childList);
        this.pluginService = new PluginService(this.currentShellService, shellEntity, this.workList);
        this.currentShellService.setProxy(currentProxy);
        this.urlText.setText(this.effectShellEntity.getString("url"));
        this.initTabs();
    }

    private void initTabs() {
        if (this.effectShellEntity.getString("type").equals("asp")) {
            for (Tab tab : this.mainTabPane.getTabs()) {
                if (!tab.getId().equals("realCmdTab") && !tab.getId().equals("tunnelTab") && !tab.getId().equals("parallelViewTab") && !tab.getId().equals("reverseTab")) continue;
                tab.setDisable(true);
            }
        } else if (this.effectShellEntity.getString("type").equals("native")) {
            for (Tab tab : this.mainTabPane.getTabs()) {
                if (!tab.getId().equals("tunnelTab") && !tab.getId().equals("reverseTab") && !tab.getId().equals("parallelViewTab") && !tab.getId().equals("pluginViewTab") && !tab.getId().equals("databaseTab") && !tab.getId().equals("sourceCodeTab")) continue;
                tab.setDisable(true);
            }
        }
        if (this.offline) {
            for (Tab tab : this.mainTabPane.getTabs()) {
                if (!tab.getId().equals("realCmdTab") && !tab.getId().equals("tunnelTab") && !tab.getId().equals("reverseTab")) continue;
                tab.setDisable(true);
            }
        }
    }

    private void showTaskCenter() {
        Alert inputDialog = Utils.getAlert(Alert.AlertType.NONE);
        inputDialog.setTitle("\u8fd0\u884c\u4e2d\u7684\u4efb\u52a1");
        inputDialog.setWidth(800.0);
        inputDialog.setResizable(true);
        Window window = inputDialog.getDialogPane().getScene().getWindow();
        window.setOnCloseRequest(e -> window.hide());
        VBox taskBox = new VBox();
        taskBox.setPrefWidth(600.0);
        taskBox.setFillWidth(true);
        taskBox.setSpacing(10.0);
        for (Task task : this.taskList) {
            if (task.getProgress() >= 1.0) continue;
            VBox taskContainer = new VBox();
            taskContainer.setSpacing(10.0);
            HBox taskItem = new HBox();
            taskItem.setSpacing(20.0);
            Label taskName = new Label("\u4efb\u52a1\u540d\u79f0\uff1a" + task.getName());
            StackPane progressPane = new StackPane();
            ProgressBar taskProgress = new ProgressBar(task.getProgress());
            taskProgress.setPrefWidth(300.0);
            Label taskPercent = new Label((int)task.getProgress() * 100 + "%");
            taskPercent.textProperty().bind(new SimpleIntegerProperty((int)task.getProgress() * 100).asString());
            progressPane.getChildren().addAll((Node[])new Node[]{taskProgress, taskPercent});
            Label taskStatus = new Label("");
            taskStatus.setTextFill(Color.RED);
            Label taskDetail = new Label("\u4efb\u52a1\u53c2\u6570\uff1a" + task.getParamObj().toString());
            taskDetail.setGraphic(new FontAwesomeIconView(FontAwesomeIcon.PAUSE));
            taskStatus.setOnMouseClicked(event -> {
                Optional<ButtonType> buttonType = Utils.showConfirmMessage("\u63d0\u793a", "\u662f\u5426\u786e\u8ba4\u7ec8\u6b62\u8be5\u4efb\u52a1");
                if (buttonType.isPresent() && buttonType.get() == ButtonType.OK) {
                    try {
                        JSONObject stopResonse = this.pluginService.stopTask(task.getName());
                        if (stopResonse.getString("status").equals("success")) {
                            VBox currentTaskBox = (VBox)((Label)event.getSource()).getParent().getParent();
                            this.taskList.remove(task);
                            taskBox.getChildren().remove(currentTaskBox);
                        }
                    }
                    catch (Exception e) {
                        e.printStackTrace();
                    }
                }
            });
            taskItem.getChildren().addAll((Node[])new Node[]{taskName, progressPane, taskStatus});
            Separator separator = new Separator();
            taskContainer.getChildren().addAll((Node[])new Node[]{taskItem, taskDetail, separator});
            taskBox.getChildren().add(taskContainer);
        }
        inputDialog.getDialogPane().setContent(taskBox);
        inputDialog.showAndWait();
    }
}

