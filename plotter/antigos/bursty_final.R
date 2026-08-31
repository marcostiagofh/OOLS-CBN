setwd("C:\\Users\\Admin\\Downloads\\SemiDisplayOpticNet")
library(extrafont)
#loadfonts(device = "win")
################################## Libraries ###################################

library(ggplot2)
library(gridExtra)
library(tidyverse)
library(plyr)

# setup
options(scipen = 999)
theme_set(theme_bw())

############################# Define colors  ##################################

#COLORS
cbn_color1 = "#000000"
cbn_color2 = "#325387"

dsn_color1 = "#2A363B"
dsn_color2 = "#CF4F4F"

sn_color1 = "#ffffff"
sn_color2 = "#B53131"

cbnhl = "#6C5B7B"
cbnhl = "#6C5B7B"

dsnhl_color = "#87C8E6"
dsnhl1 = "#BEDCEB"


############################# Define imgs paremeters ######################

scale_imgs <- 1

IMG_height = 15
IMG_width = 20

text_size <- 30
x_title_size <- 25
y_title_size <- 25
x_text_size <- 25
y_text_size <- 25

num_sim <- 1


############################# Reading tables  ##################################

throughput.table <- read.csv(".\\csv_data\\bursty-0.4-1\\throughput.csv")

############################# throughput  ##################################


throughput.table["abb"] <- revalue(throughput.table$project, 
                                   c("CBOpticalNet-master" = "CBN",
                                     "CBOpticalNet" = "OOLS-1H(CBN)",
                                     "CBOpticalNet-2H-LRU" = "OOLS(CBN)",
                                     "SemiDisplayOpticNet-master" = "DSN",
                                     "SemiDisplayOpticNet" = "OOLS-1H(DSN)",
									 "SemiDisplayOpticNet-2H" = "OOLS-2H(DSN)",
									 "SemiDisplayOpticNet-2H-LFU" = "OOLS-2H(DSN,LFU)",
									 "SemiDisplayOpticNet-2H-LRU" = "OOLS(DSN)",
									 "SemiDisplayOpticNet-2H-LRU" = "OOLS(DSN)",
									 "SemiDisplayOpticNet-LFU" = "DSN(OP,LFU)",
									 "SemiDisplayOpticNet-LRU" = "DSN(OP,LRU)")) 
                                     #"SemiDisplayOpticNet-AP" = "DSN^{OPAP}"))
throughput.table$abb <- factor(throughput.table$abb, levels = c(  "CBN", "DSN", "SN" , "OOLS(CBN)", "OOLS(DSN)", "OOLS(SN)" )) 


#throughput.table %>% filter(
#  size %in% c(100)) -> throughput.table

# Init Ggplot Base Plot
throughput.plot <- ggplot(throughput.table, aes(x = value, fill = project)) +
  geom_density(aes(y = ..count..), alpha = 0.67) 

# Modify theme components -------------------------------------------
throughput.plot <- throughput.plot + theme(text = element_text(family="Times", size = text_size),
                                           plot.title = element_blank(),
                                           plot.subtitle = element_blank(),
                                           plot.caption = element_blank(),
                                           axis.title.x = element_text(size = x_title_size),
                                           axis.title.y = element_text(size = y_title_size),
                                           axis.text.x = element_text(size = x_text_size, color = "black"),
                                           axis.text.y = element_text(size = y_text_size, color = "black"),
                                           #legend.text = element_text(size = text_size),
                                           legend.title = element_blank(),
                                           legend.position = c(0.75, 0.77)) #+
  #facet_grid(. ~ size)

throughput.plot <- throughput.plot + theme(
											panel.grid.minor = element_blank(),
                                            panel.grid.major = element_blank()) +
  labs(x = expression(paste("Time (rounds) x", 10^4)), y = "Requests completed/round") +
  scale_fill_manual(values = c(cbn_color1, dsn_color1, sn_color1, cbn_color2, dsn_color2, sn_color2)) + 
  scale_y_continuous(lim = c(0, 2), breaks = seq(0, 5, 0.2)) +
  scale_x_continuous(labels = function(x){paste0(x/10000)}, limits = c(0, 30000)) 

plot(throughput.plot)

ggsave(filename = "./output/bursty-0.4-1/throughput.pdf", units = "cm",
        width = IMG_width, height = IMG_height, scale = scale_imgs)
