import javax.swing.*;
import javax.swing.border.TitledBorder;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import javax.swing.event.ChangeEvent;
import javax.swing.event.ChangeListener;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;

public class AppSmartClpInterface extends JFrame {
    private JTabbedPane tabbedPane;
    private JTextArea logArea;
    private JButton connectButton, disconnectButton, readButton, writeButton;
    private JLabel statusLabel;
    
    // Cores
    private Color bgWhite = new Color(245, 245, 245);
    private Color bgLightBlue = new Color(173, 216, 230);
    private Color textDark = new Color(50, 50, 50);
    private Color accentBlue = new Color(30, 144, 255);
    
    // Cores das caixas
    private Color corVazio = new Color(240, 240, 240);
    private Color corPreto = Color.BLACK;
    private Color corVermelho = Color.RED;
    private Color corAzul = Color.BLUE;
    
    // IPs dos setores
    private final String IP_ESTOQUE = "10.74.241.10";
    private final String IP_PROCESSO = "10.74.241.20";
    private final String IP_MONTAGEM = "10.74.241.30";
    private final String IP_EXPEDICAO = "10.74.241.40";
    private final int PORTA_PADRAO = 102;
    
    // Componentes específicos de cada aba
    private JTextField[] ipFields = new JTextField[4];
    private JTextField[] dbFields = new JTextField[4];
    private JTextField[] startFields = new JTextField[4];
    private JTextField[] tipoFields = new JTextField[4];
    private JTextField[] valorFields = new JTextField[4];
    private JPanel[] meterPanels = new JPanel[4];
    private String[] setorNomes = {"ESTOQUE", "PROCESSO", "MONTAGEM", "EXPEDIÇÃO"};
    
    // Conexões com CLP para cada setor
    private PlcConnector[] connectors = new PlcConnector[4];
    private boolean[] connected = new boolean[4];
    
    // Matriz para representar as caixas do estoque
    private int[][] estoqueCaixas = new int[5][6]; // 0=vazio, 1=preto, 2=vermelho, 3=azul
    private Random random = new Random();
    
    public AppSmartClpInterface() {
        setTitle("APP SMART CLP - Interface de Comunicação S7");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());
        getContentPane().setBackground(bgWhite);
        
        // Inicializa estoque com valores aleatórios
        inicializarEstoque();
        
        // Inicializa os conectores
        inicializarConectores();
        
        // Painel superior
        JPanel topPanel = new JPanel();
        topPanel.setBackground(bgLightBlue);
        topPanel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        
        JLabel titleLabel = new JLabel("APP SMART CLP");
        titleLabel.setFont(new Font("Arial", Font.BOLD, 32));
        titleLabel.setForeground(textDark);
        topPanel.add(titleLabel);
        
        add(topPanel, BorderLayout.NORTH);
        
        // Criando o TabbedPane
        tabbedPane = new JTabbedPane();
        tabbedPane.setBackground(bgWhite);
        tabbedPane.setForeground(textDark);
        tabbedPane.setFont(new Font("Arial", Font.BOLD, 14));
        
        // Adicionando as abas
        tabbedPane.addTab("ESTOQUE", criarAbaEstoque());
        tabbedPane.addTab("PROCESSO", criarAbaPadrao(1));
        tabbedPane.addTab("MONTAGEM", criarAbaPadrao(2));
        tabbedPane.addTab("EXPEDIÇÃO", criarAbaPadrao(3));
        
        // Listener para quando mudar de aba
        tabbedPane.addChangeListener(new ChangeListener() {
            public void stateChanged(ChangeEvent e) {
                int index = tabbedPane.getSelectedIndex();
                atualizarStatusConexao(index);
                log("Aba selecionada: " + setorNomes[index]);
            }
        });
        
        add(tabbedPane, BorderLayout.CENTER);
        
        // Painel inferior
        JPanel southPanel = new JPanel(new BorderLayout());
        southPanel.setBackground(bgLightBlue);
        
        // Painel de botões
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 20, 10));
        buttonPanel.setBackground(bgLightBlue);
        
        connectButton = createMainButton("CONECTAR", accentBlue);
        disconnectButton = createMainButton("DESCONECTAR", new Color(220, 20, 60));
        readButton = createMainButton("LEITURA", new Color(50, 150, 50));
        writeButton = createMainButton("ESCRITA", new Color(255, 140, 0));
        
        buttonPanel.add(connectButton);
        buttonPanel.add(disconnectButton);
        buttonPanel.add(readButton);
        buttonPanel.add(writeButton);
        
        southPanel.add(buttonPanel, BorderLayout.NORTH);
        
        // Área de log
        logArea = new JTextArea(6, 50);
        logArea.setEditable(false);
        logArea.setBackground(Color.WHITE);
        logArea.setForeground(textDark);
        logArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
        JScrollPane scrollPane = new JScrollPane(logArea);
        scrollPane.setBorder(BorderFactory.createTitledBorder(
            BorderFactory.createLineBorder(accentBlue),
            "LOG DE OPERAÇÕES",
            TitledBorder.DEFAULT_JUSTIFICATION,
            TitledBorder.DEFAULT_POSITION,
            new Font("Arial", Font.BOLD, 12),
            accentBlue
        ));
        southPanel.add(scrollPane, BorderLayout.CENTER);
        
        // Status
        statusLabel = new JLabel(" Desconectado ");
        statusLabel.setForeground(new Color(220, 20, 60));
        statusLabel.setFont(new Font("Arial", Font.BOLD, 12));
        statusLabel.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));
        southPanel.add(statusLabel, BorderLayout.SOUTH);
        
        add(southPanel, BorderLayout.SOUTH);
        
        // Ações dos botões
        connectButton.addActionListener(e -> connect());
        disconnectButton.addActionListener(e -> disconnect());
        readButton.addActionListener(e -> read());
        writeButton.addActionListener(e -> write());
        
        setSize(900, 750);
        setLocationRelativeTo(null);
    }
    
    private void inicializarConectores() {
        try {
            connectors[0] = new PlcConnector(IP_ESTOQUE, PORTA_PADRAO);
            connectors[1] = new PlcConnector(IP_PROCESSO, PORTA_PADRAO);
            connectors[2] = new PlcConnector(IP_MONTAGEM, PORTA_PADRAO);
            connectors[3] = new PlcConnector(IP_EXPEDICAO, PORTA_PADRAO);
            
            for (int i = 0; i < 4; i++) {
                connected[i] = false;
            }
            
            log("Conectores inicializados para todos os setores");
        } catch (Exception e) {
            log("Erro ao inicializar conectores: " + e.getMessage());
        }
    }
    
    private void inicializarEstoque() {
        for (int i = 0; i < 5; i++) {
            for (int j = 0; j < 6; j++) {
                estoqueCaixas[i][j] = random.nextInt(4);
            }
        }
    }
    
    private void atualizarStatusConexao(int aba) {
        if (connected[aba]) {
            statusLabel.setText(" Conectado - " + setorNomes[aba]);
            statusLabel.setForeground(new Color(50, 150, 50));
        } else {
            statusLabel.setText(" Desconectado ");
            statusLabel.setForeground(new Color(220, 20, 60));
        }
    }
    
    private JPanel criarAbaEstoque() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(bgWhite);
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        
        // Painel superior com campos de entrada
        JPanel camposPanel = new JPanel(new GridBagLayout());
        camposPanel.setBackground(bgWhite);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 10, 5, 10);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        
        // IP
        gbc.gridx = 0; gbc.gridy = 0;
        JLabel ipLabel = new JLabel("IP:");
        ipLabel.setForeground(textDark);
        ipLabel.setFont(new Font("Arial", Font.BOLD, 14));
        camposPanel.add(ipLabel, gbc);
        
        gbc.gridx = 1; gbc.gridy = 0; gbc.gridwidth = 3;
        ipFields[0] = new JTextField(20);
        ipFields[0].setText(IP_ESTOQUE);
        ipFields[0].setBackground(bgLightBlue);
        ipFields[0].setForeground(textDark);
        ipFields[0].setEditable(false);
        ipFields[0].setFont(new Font("Monospaced", Font.BOLD, 14));
        camposPanel.add(ipFields[0], gbc);
        
        // DB
        gbc.gridx = 0; gbc.gridy = 1; gbc.gridwidth = 1;
        JLabel dbLabel = new JLabel("DB:");
        dbLabel.setForeground(textDark);
        dbLabel.setFont(new Font("Arial", Font.BOLD, 14));
        camposPanel.add(dbLabel, gbc);
        
        gbc.gridx = 1; gbc.gridy = 1;
        dbFields[0] = new JTextField(10);
        dbFields[0].setText("1");
        dbFields[0].setBackground(Color.WHITE);
        dbFields[0].setForeground(textDark);
        camposPanel.add(dbFields[0], gbc);
        
        // START
        gbc.gridx = 2; gbc.gridy = 1;
        JLabel startLabel = new JLabel("START:");
        startLabel.setForeground(textDark);
        startLabel.setFont(new Font("Arial", Font.BOLD, 14));
        camposPanel.add(startLabel, gbc);
        
        gbc.gridx = 3; gbc.gridy = 1;
        startFields[0] = new JTextField(10);
        startFields[0].setText("0");
        startFields[0].setBackground(Color.WHITE);
        startFields[0].setForeground(textDark);
        camposPanel.add(startFields[0], gbc);
        
        // TIPO
        gbc.gridx = 0; gbc.gridy = 2; gbc.gridwidth = 1;
        JLabel tipoLabel = new JLabel("TIPO:");
        tipoLabel.setForeground(textDark);
        tipoLabel.setFont(new Font("Arial", Font.BOLD, 14));
        camposPanel.add(tipoLabel, gbc);
        
        gbc.gridx = 1; gbc.gridy = 2; gbc.gridwidth = 3;
        tipoFields[0] = new JTextField(30);
        tipoFields[0].setText("1-Bit, 2-Byte, 3-Int, 4-Float, 5-String");
        tipoFields[0].setBackground(bgLightBlue);
        tipoFields[0].setForeground(textDark);
        tipoFields[0].setEditable(false);
        camposPanel.add(tipoFields[0], gbc);
        
        // VALOR
        gbc.gridx = 0; gbc.gridy = 3; gbc.gridwidth = 1;
        JLabel valorLabel = new JLabel("VALOR:");
        valorLabel.setForeground(textDark);
        valorLabel.setFont(new Font("Arial", Font.BOLD, 14));
        camposPanel.add(valorLabel, gbc);
        
        gbc.gridx = 1; gbc.gridy = 3; gbc.gridwidth = 3;
        valorFields[0] = new JTextField(30);
        valorFields[0].setBackground(Color.WHITE);
        valorFields[0].setForeground(textDark);
        camposPanel.add(valorFields[0], gbc);
        
        panel.add(camposPanel, BorderLayout.NORTH);
        
        // Painel de visualização do estoque
        JPanel estoquePanel = new JPanel(new GridLayout(5, 1, 5, 10));
        estoquePanel.setBackground(bgWhite);
        estoquePanel.setBorder(BorderFactory.createTitledBorder(
            BorderFactory.createLineBorder(accentBlue, 2),
            "VISUALIZAÇÃO DO ESTOQUE",
            TitledBorder.CENTER,
            TitledBorder.TOP,
            new Font("Arial", Font.BOLD, 14),
            accentBlue
        ));
        
        for (int patamar = 0; patamar < 5; patamar++) {
            JPanel patamarPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 5));
            patamarPanel.setBackground(bgWhite);
            
            JLabel patamarLabel = new JLabel("Patamar " + (patamar + 1) + ":");
            patamarLabel.setFont(new Font("Arial", Font.BOLD, 12));
            patamarLabel.setForeground(textDark);
            patamarPanel.add(patamarLabel);
            
            for (int caixa = 0; caixa < 6; caixa++) {
                int pat = patamar;
                int cx = caixa;
                
                JButton caixaBtn = new JButton() {
                    @Override
                    protected void paintComponent(Graphics g) {
                        super.paintComponent(g);
                        Graphics2D g2d = (Graphics2D) g;
                        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                        
                        int valor = estoqueCaixas[pat][cx];
                        switch(valor) {
                            case 0: g2d.setColor(corVazio); break;
                            case 1: g2d.setColor(corPreto); break;
                            case 2: g2d.setColor(corVermelho); break;
                            case 3: g2d.setColor(corAzul); break;
                        }
                        
                        g2d.fillRect(2, 2, 46, 46);
                        g2d.setColor(Color.GRAY);
                        g2d.drawRect(2, 2, 46, 46);
                        
                        g2d.setColor(valor == 0 ? Color.GRAY : Color.WHITE);
                        g2d.setFont(new Font("Arial", Font.BOLD, 10));
                        g2d.drawString("C" + (cx + 1), 15, 30);
                    }
                };
                
                caixaBtn.setPreferredSize(new Dimension(50, 50));
                caixaBtn.setBackground(bgWhite);
                caixaBtn.setBorderPainted(false);
                caixaBtn.setFocusPainted(false);
                caixaBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
                
                String status = switch(estoqueCaixas[patamar][caixa]) {
                    case 0 -> "Vazio";
                    case 1 -> "Preto";
                    case 2 -> "Vermelho";
                    case 3 -> "Azul";
                    default -> "";
                };
                caixaBtn.setToolTipText("Patamar " + (patamar + 1) + " - Caixa " + (caixa + 1) + ": " + status);
                
                caixaBtn.addActionListener(e -> {
                    String[] opcoes = {"Vazio (0)", "Preto (1)", "Vermelho (2)", "Azul (3)"};
                    int escolha = JOptionPane.showOptionDialog(this,
                        "Selecione o status da caixa:",
                        "Alterar Caixa - Pat " + (pat + 1) + " Cx " + (cx + 1),
                        JOptionPane.DEFAULT_OPTION,
                        JOptionPane.QUESTION_MESSAGE,
                        null,
                        opcoes,
                        opcoes[0]);
                    
                    if (escolha >= 0) {
                        estoqueCaixas[pat][cx] = escolha;
                        caixaBtn.repaint();
                        log("Caixa alterada: Patamar " + (pat + 1) + " - Caixa " + (cx + 1) + " -> " + opcoes[escolha]);
                        
                        // Escrever no CLP se estiver conectado
                        if (connected[0]) {
                            try {
                                // Exemplo: escrever o valor da caixa em um DB específico
                                // Ajuste conforme sua necessidade
                                int db = Integer.parseInt(dbFields[0].getText());
                                int start = Integer.parseInt(startFields[0].getText()) + (pat * 6 + cx);
                                connectors[0].writeByte(db, start, (byte) escolha);
                                log("Valor escrito no CLP: " + escolha);
                            } catch (Exception ex) {
                                log("Erro ao escrever no CLP: " + ex.getMessage());
                            }
                        }
                    }
                });
                
                patamarPanel.add(caixaBtn);
            }
            
            estoquePanel.add(patamarPanel);
        }
        
        // Painel de legenda
        JPanel legendaPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 20, 5));
        legendaPanel.setBackground(bgLightBlue);
        legendaPanel.setBorder(BorderFactory.createEmptyBorder(5, 0, 5, 0));
        
        legendaPanel.add(criarLegendaItem("Vazio", corVazio, Color.BLACK));
        legendaPanel.add(criarLegendaItem("Preto", corPreto, Color.WHITE));
        legendaPanel.add(criarLegendaItem("Vermelho", corVermelho, Color.WHITE));
        legendaPanel.add(criarLegendaItem("Azul", corAzul, Color.WHITE));
        
        JPanel centerPanel = new JPanel(new BorderLayout());
        centerPanel.setBackground(bgWhite);
        centerPanel.add(estoquePanel, BorderLayout.CENTER);
        centerPanel.add(legendaPanel, BorderLayout.SOUTH);
        
        panel.add(centerPanel, BorderLayout.CENTER);
        
        return panel;
    }
    
    private JPanel criarLegendaItem(String texto, Color cor, Color textColor) {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 0));
        panel.setBackground(bgLightBlue);
        
        JPanel corPanel = new JPanel();
        corPanel.setPreferredSize(new Dimension(20, 20));
        corPanel.setBackground(cor);
        corPanel.setBorder(BorderFactory.createLineBorder(Color.GRAY));
        
        JLabel label = new JLabel(texto);
        label.setForeground(textDark);
        label.setFont(new Font("Arial", Font.PLAIN, 12));
        
        panel.add(corPanel);
        panel.add(label);
        
        return panel;
    }
    
    private JPanel criarAbaPadrao(int index) {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(bgWhite);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8, 10, 8, 10);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        
        // IP
        gbc.gridx = 0; gbc.gridy = 0;
        JLabel ipLabel = new JLabel("IP:");
        ipLabel.setForeground(textDark);
        ipLabel.setFont(new Font("Arial", Font.BOLD, 14));
        panel.add(ipLabel, gbc);
        
        gbc.gridx = 1; gbc.gridy = 0; gbc.gridwidth = 2;
        ipFields[index] = new JTextField(20);
        ipFields[index].setText(getIpPorIndex(index));
        ipFields[index].setBackground(bgLightBlue);
        ipFields[index].setForeground(textDark);
        ipFields[index].setEditable(false);
        ipFields[index].setFont(new Font("Monospaced", Font.BOLD, 14));
        panel.add(ipFields[index], gbc);
        
        // DB
        gbc.gridx = 0; gbc.gridy = 1; gbc.gridwidth = 1;
        JLabel dbLabel = new JLabel("DB:");
        dbLabel.setForeground(textDark);
        dbLabel.setFont(new Font("Arial", Font.BOLD, 14));
        panel.add(dbLabel, gbc);
        
        gbc.gridx = 1; gbc.gridy = 1; gbc.gridwidth = 2;
        dbFields[index] = new JTextField(20);
        dbFields[index].setText("1");
        dbFields[index].setBackground(Color.WHITE);
        dbFields[index].setForeground(textDark);
        panel.add(dbFields[index], gbc);
        
        // START
        gbc.gridx = 0; gbc.gridy = 2; gbc.gridwidth = 1;
        JLabel startLabel = new JLabel("START:");
        startLabel.setForeground(textDark);
        startLabel.setFont(new Font("Arial", Font.BOLD, 14));
        panel.add(startLabel, gbc);
        
        gbc.gridx = 1; gbc.gridy = 2; gbc.gridwidth = 2;
        startFields[index] = new JTextField(20);
        startFields[index].setText("0");
        startFields[index].setBackground(Color.WHITE);
        startFields[index].setForeground(textDark);
        panel.add(startFields[index], gbc);
        
        // TIPO
        gbc.gridx = 0; gbc.gridy = 3; gbc.gridwidth = 1;
        JLabel tipoLabel = new JLabel("TIPO:");
        tipoLabel.setForeground(textDark);
        tipoLabel.setFont(new Font("Arial", Font.BOLD, 14));
        panel.add(tipoLabel, gbc);
        
        gbc.gridx = 1; gbc.gridy = 3; gbc.gridwidth = 2;
        tipoFields[index] = new JTextField(20);
        tipoFields[index].setText("1-Bit, 2-Byte, 3-Int, 4-Float, 5-String");
        tipoFields[index].setBackground(bgLightBlue);
        tipoFields[index].setForeground(textDark);
        tipoFields[index].setEditable(false);
        panel.add(tipoFields[index], gbc);
        
        // VALOR
        gbc.gridx = 0; gbc.gridy = 4; gbc.gridwidth = 1;
        JLabel valorLabel = new JLabel("VALOR:");
        valorLabel.setForeground(textDark);
        valorLabel.setFont(new Font("Arial", Font.BOLD, 14));
        panel.add(valorLabel, gbc);
        
        gbc.gridx = 1; gbc.gridy = 4; gbc.gridwidth = 2;
        valorFields[index] = new JTextField(20);
        valorFields[index].setBackground(Color.WHITE);
        valorFields[index].setForeground(textDark);
        panel.add(valorFields[index], gbc);
        
        return panel;
    }
    
    private JButton createMainButton(String text, Color bgColor) {
        JButton button = new JButton(text);
        button.setBackground(bgColor);
        button.setForeground(Color.WHITE);
        button.setFont(new Font("Arial", Font.BOLD, 16));
        button.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(Color.WHITE, 2),
            BorderFactory.createEmptyBorder(10, 20, 10, 20)
        ));
        button.setFocusPainted(false);
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));
        
        button.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseEntered(java.awt.event.MouseEvent evt) {
                button.setBackground(bgColor.brighter());
            }
            public void mouseExited(java.awt.event.MouseEvent evt) {
                button.setBackground(bgColor);
            }
        });
        
        return button;
    }
    
    private String getIpPorIndex(int index) {
        return switch(index) {
            case 0 -> IP_ESTOQUE;
            case 1 -> IP_PROCESSO;
            case 2 -> IP_MONTAGEM;
            case 3 -> IP_EXPEDICAO;
            default -> "";
        };
    }
    
    private int getAbaSelecionada() {
        return tabbedPane.getSelectedIndex();
    }
    
    private void connect() {
        int aba = getAbaSelecionada();
        String setor = setorNomes[aba];
        
        if (connected[aba]) {
            log("Já está conectado ao " + setor);
            return;
        }
        
        log("Conectando ao CLP do setor " + setor + "...");
        
        // Executa em thread separada para não travar a interface
        new Thread(() -> {
            try {
                connectors[aba].connect();
                connected[aba] = true;
                
                SwingUtilities.invokeLater(() -> {
                    statusLabel.setText(" Conectado - " + setor);
                    statusLabel.setForeground(new Color(50, 150, 50));
                    log("Conectado com sucesso ao " + setor + "!");
                });
            } catch (Exception ex) {
                SwingUtilities.invokeLater(() -> {
                    log("Erro ao conectar ao " + setor + ": " + ex.getMessage());
                    JOptionPane.showMessageDialog(this, 
                        "Erro de conexão: " + ex.getMessage(), 
                        "Falha na Conexão", 
                        JOptionPane.ERROR_MESSAGE);
                });
            }
        }).start();
    }
    
    private void disconnect() {
        int aba = getAbaSelecionada();
        String setor = setorNomes[aba];
        
        if (!connected[aba]) {
            log("Já está desconectado do " + setor);
            return;
        }
        
        log("Desconectando do setor " + setor + "...");
        
        new Thread(() -> {
            try {
                connectors[aba].disconnect();
                connected[aba] = false;
                
                SwingUtilities.invokeLater(() -> {
                    statusLabel.setText(" Desconectado ");
                    statusLabel.setForeground(new Color(220, 20, 60));
                    log("Desconectado do " + setor);
                });
            } catch (Exception ex) {
                SwingUtilities.invokeLater(() -> {
                    log("Erro ao desconectar: " + ex.getMessage());
                });
            }
        }).start();
    }
    
    private void read() {
        int aba = getAbaSelecionada();
        String setor = setorNomes[aba];
        
        if (!connected[aba]) {
            JOptionPane.showMessageDialog(this, 
                "Conecte-se ao CLP primeiro!", 
                "Sem Conexão", 
                JOptionPane.WARNING_MESSAGE);
            return;
        }
        
        try {
            int db = Integer.parseInt(dbFields[aba].getText());
            int start = Integer.parseInt(startFields[aba].getText());
            
            if (aba == 0) { // Estoque
                lerEstoque(db, start);
            } else {
                String[] tipos = {"Bit", "Byte", "Int", "Float", "String"};
                int tipo = JOptionPane.showOptionDialog(this,
                    "Selecione o tipo de leitura para " + setor + ":",
                    "Tipo de Leitura",
                    JOptionPane.DEFAULT_OPTION,
                    JOptionPane.QUESTION_MESSAGE,
                    null,
                    tipos,
                    tipos[0]);
                
                if (tipo >= 0) {
                    lerVariavel(aba, db, start, tipo);
                }
            }
        } catch (NumberFormatException ex) {
            log("Erro: DB e START devem ser números válidos!");
            JOptionPane.showMessageDialog(this, 
                "DB e START devem ser números válidos!", 
                "Erro de Validação", 
                JOptionPane.ERROR_MESSAGE);
        }
    }
    
    private void lerEstoque(int db, int start) {
        log("Lendo estoque do CLP...");
        
        new Thread(() -> {
            try {
                // Lê cada posição do estoque
                for (int i = 0; i < 5; i++) {
                    for (int j = 0; j < 6; j++) {
                        int endereco = start + (i * 6 + j);
                        byte valor = connectors[0].readByte(db, endereco);
                        estoqueCaixas[i][j] = valor & 0xFF; // Converte para int (0-255)
                    }
                }
                
                SwingUtilities.invokeLater(() -> {
                    // Atualiza a visualização
                    Component[] components = ((JPanel)tabbedPane.getComponentAt(0)).getComponents();
                    for (Component comp : components) {
                        if (comp instanceof JPanel) {
                            comp.repaint();
                        }
                    }
                    
                    // Mostra resumo
                    int vazio = 0, preto = 0, vermelho = 0, azul = 0;
                    for (int i = 0; i < 5; i++) {
                        for (int j = 0; j < 6; j++) {
                            switch(estoqueCaixas[i][j]) {
                                case 0: vazio++; break;
                                case 1: preto++; break;
                                case 2: vermelho++; break;
                                case 3: azul++; break;
                            }
                        }
                    }
                    
                    String resultado = String.format("Estoque lido: Vazios=%d, Pretos=%d, Vermelhos=%d, Azuis=%d", 
                        vazio, preto, vermelho, azul);
                    log(resultado);
                    JOptionPane.showMessageDialog(this, resultado, "Leitura do Estoque", JOptionPane.INFORMATION_MESSAGE);
                });
                
            } catch (Exception ex) {
                SwingUtilities.invokeLater(() -> {
                    log("Erro ao ler estoque: " + ex.getMessage());
                    JOptionPane.showMessageDialog(this, 
                        "Erro na leitura: " + ex.getMessage(), 
                        "Erro", 
                        JOptionPane.ERROR_MESSAGE);
                });
            }
        }).start();
    }
    
    private void lerVariavel(int aba, int db, int start, int tipo) {
        String setor = setorNomes[aba];
        String tipoNome = switch(tipo) {
            case 0 -> "Bit";
            case 1 -> "Byte";
            case 2 -> "Int";
            case 3 -> "Float";
            case 4 -> "String";
            default -> "Desconhecido";
        };
        
        log("Lendo " + tipoNome + " do " + setor + " (DB" + db + ", offset " + start + ")...");
        
        new Thread(() -> {
            try {
                Object resultado = null;
                
                switch(tipo) {
                    case 0: // Bit
                        resultado = connectors[aba].readBit(db, start, 0);
                        break;
                    case 1: // Byte
                        resultado = connectors[aba].readByte(db, start);
                        break;
                    case 2: // Int
                        resultado = connectors[aba].readInt(db, start);
                        break;
                    case 3: // Float
                        resultado = connectors[aba].readFloat(db, start);
                        break;
                    case 4: // String
                        int size = Integer.parseInt(JOptionPane.showInputDialog(this, 
                            "Tamanho da String:", 
                            "10"));
                        resultado = connectors[aba].readString(db, start, size);
                        break;
                }
                
                final Object valorLido = resultado;
                SwingUtilities.invokeLater(() -> {
                    log("Valor lido: " + valorLido);
                    JOptionPane.showMessageDialog(AppSmartClpInterface.this, 
                        "Valor lido: " + valorLido, 
                        "Resultado da Leitura - " + setor, 
                        JOptionPane.INFORMATION_MESSAGE);
                });
                
            } catch (Exception ex) {
                SwingUtilities.invokeLater(() -> {
                    log("Erro na leitura: " + ex.getMessage());
                    JOptionPane.showMessageDialog(AppSmartClpInterface.this, 
                        "Erro na leitura: " + ex.getMessage(), 
                        "Erro", 
                        JOptionPane.ERROR_MESSAGE);
                });
            }
        }).start();
    }
    
    private void write() {
        int aba = getAbaSelecionada();
        String setor = setorNomes[aba];
        
        if (!connected[aba]) {
            JOptionPane.showMessageDialog(this, 
                "Conecte-se ao CLP primeiro!", 
                "Sem Conexão", 
                JOptionPane.WARNING_MESSAGE);
            return;
        }
        
        String valor = valorFields[aba].getText();
        if (valor.isEmpty()) {
            JOptionPane.showMessageDialog(this, 
                "Digite um valor no campo VALOR da aba " + setor, 
                "Aviso", 
                JOptionPane.WARNING_MESSAGE);
            return;
        }
        
        try {
            int db = Integer.parseInt(dbFields[aba].getText());
            int start = Integer.parseInt(startFields[aba].getText());
            
            String[] tipos = {"Bit", "Byte", "Int", "Float", "String"};
            int tipo = JOptionPane.showOptionDialog(this,
                "Selecione o tipo de escrita para " + setor + ":",
                "Tipo de Escrita",
                JOptionPane.DEFAULT_OPTION,
                JOptionPane.QUESTION_MESSAGE,
                null,
                tipos,
                tipos[0]);
            
            if (tipo >= 0) {
                escreverVariavel(aba, db, start, tipo, valor);
            }
            
        } catch (NumberFormatException ex) {
            log("Erro: DB e START devem ser números válidos!");
            JOptionPane.showMessageDialog(this, 
                "DB e START devem ser números válidos!", 
                "Erro de Validação", 
                JOptionPane.ERROR_MESSAGE);
        }
    }
    
    private void escreverVariavel(int aba, int db, int start, int tipo, String valorStr) {
        String setor = setorNomes[aba];
        String tipoNome = switch(tipo) {
            case 0 -> "Bit";
            case 1 -> "Byte";
            case 2 -> "Int";
            case 3 -> "Float";
            case 4 -> "String";
            default -> "Desconhecido";
        };
        
        log("Escrevendo " + tipoNome + " no " + setor + " (DB" + db + ", offset " + start + "): " + valorStr);
        
        new Thread(() -> {
            try {
                boolean sucesso = false;
                
                switch(tipo) {
                    case 0: // Bit
                        sucesso = connectors[aba].writeBit(db, start, 0, Boolean.parseBoolean(valorStr));
                        break;
                    case 1: // Byte
                        sucesso = connectors[aba].writeByte(db, start, Byte.parseByte(valorStr));
                        break;
                    case 2: // Int
                        sucesso = connectors[aba].writeInt(db, start, Integer.parseInt(valorStr));
                        break;
                    case 3: // Float
                        sucesso = connectors[aba].writeFloat(db, start, Float.parseFloat(valorStr));
                        break;
                    case 4: // String
                        sucesso = connectors[aba].writeString(db, start, valorStr.length(), valorStr);
                        break;
                }
                
                final boolean resultado = sucesso;
                SwingUtilities.invokeLater(() -> {
                    if (resultado) {
                        log("Escrita realizada com sucesso no " + setor);
                        JOptionPane.showMessageDialog(AppSmartClpInterface.this, 
                            "Escrita realizada com sucesso!", 
                            "Sucesso - " + setor, 
                            JOptionPane.INFORMATION_MESSAGE);
                    } else {
                        log("Falha na escrita no " + setor);
                        JOptionPane.showMessageDialog(AppSmartClpInterface.this, 
                            "Falha na escrita!", 
                            "Erro - " + setor, 
                            JOptionPane.ERROR_MESSAGE);
                    }
                });
                
            } catch (Exception ex) {
                SwingUtilities.invokeLater(() -> {
                    log("Erro na escrita: " + ex.getMessage());
                    JOptionPane.showMessageDialog(AppSmartClpInterface.this, 
                        "Erro na escrita: " + ex.getMessage(), 
                        "Erro", 
                        JOptionPane.ERROR_MESSAGE);
                });
            }
        }).start();
    }
    
    private void log(String message) {
        SwingUtilities.invokeLater(() -> {
            logArea.append("[" + new java.util.Date().toString().substring(11, 19) + "] " + message + "\n");
            logArea.setCaretPosition(logArea.getDocument().getLength());
        });
    }
    
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception e) {
                e.printStackTrace();
            }
            new AppSmartClpInterface().setVisible(true);
        });
    }
}